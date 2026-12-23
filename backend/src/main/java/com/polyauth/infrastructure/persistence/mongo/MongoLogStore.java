/* 文件说明：MongoLogStore 属于基础设施实现，负责MongoLogStore相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.mongo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.service.port.log.LogStore;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * MongoDB 审计日志存储。
 *
 * <p>Spring Data MongoDB 持久化，文档集合只追加；数值主键由
 * {@code iam_sequence} 集合原子自增，避免依赖 MongoDB ObjectId 破坏外部契约。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.log-store", havingValue = "mongodb", matchIfMissing = true)
public class MongoLogStore implements LogStore {

    public static final String TYPE_ACTION = "ACTION";
    public static final String TYPE_PERMISSION_CHANGE = "PERMISSION_CHANGE";
    private static final Set<String> LOG_TYPES = Set.of(TYPE_ACTION, TYPE_PERMISSION_CHANGE);
    private static final int MAX_EXPORT_ROWS = 100_000;
    private static final String SEQUENCE_ID = "audit_log";

    private final MongoTemplate mongoTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 封装与记录相关的辅助处理能力。
     */
    @Override
    public void record(Long userId, String username, String systemCode, String action,
                       String target, String detail, String clientIp, boolean success,
                       String errorMsg, String requestId) {
        AuditLogDocument document = new AuditLogDocument();
        document.setLogId(nextLogId());
        document.setLogType(TYPE_ACTION);
        document.setUserId(userId);
        document.setUsername(username);
        document.setSystemCode(systemCode);
        document.setAction(action);
        document.setTarget(target);
        document.setDetail(buildDetail(detail, errorMsg));
        document.setIp(clientIp);
        document.setSuccess(success ? 1 : 0);
        document.setRequestId(requestId);
        document.setOperateTime(LocalDateTime.now());
        mongoTemplate.insert(document);
    }

    /**
     * 封装与记录权限变更相关的辅助处理能力。
     */
    @Override
    public void recordPermissionChange(Long operatorId, String systemCode, String action,
                                       String target, Object before, Object after,
                                       String clientIp, String requestId) {
        AuditLogDocument document = new AuditLogDocument();
        document.setLogId(nextLogId());
        document.setLogType(TYPE_PERMISSION_CHANGE);
        document.setUserId(operatorId);
        document.setSystemCode(systemCode);
        document.setAction(action);
        document.setTarget(target);
        document.setBeforeSnapshot(toJson(before));
        document.setAfterSnapshot(toJson(after));
        document.setIp(clientIp);
        document.setSuccess(1);
        document.setRequestId(requestId);
        document.setOperateTime(LocalDateTime.now());
        mongoTemplate.insert(document);
    }

    /**
     * 查询日志。
     */
    @Override
    public Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                                  String logType, LocalDateTime startTime,
                                  LocalDateTime endTime) {
        return queryLogs(pageable, userId, systemCode, logType,
                null, null, null, startTime, endTime);
    }

    /**
     * 查询日志。
     */
    @Override
    public Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                                  String logType, String username, String action,
                                  Integer success, LocalDateTime startTime,
                                  LocalDateTime endTime) {
        Criteria criteria = buildCriteria(userId, systemCode, logType, username,
                action, success, startTime, endTime);
        Query countQuery = new Query(criteria);
        long total = mongoTemplate.count(countQuery, AuditLogDocument.class);
        Sort sort = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.DESC, "operateTime");
        Query query = new Query(criteria)
                .with(PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort));
        List<IamLog> items = mongoTemplate.find(query, AuditLogDocument.class).stream()
                .map(this::toIamLog)
                .toList();
        return new PageImpl<>(items, pageable, total);
    }

    /**
     * 封装与导出日志相关的辅助处理能力。
     */
    @Override
    public List<IamLog> exportLogs(Long userId, String systemCode, String logType,
                                   String username, String action, Integer success,
                                   LocalDateTime startTime, LocalDateTime endTime) {
        Criteria criteria = buildCriteria(userId, systemCode, logType, username,
                action, success, startTime, endTime);
        long total = mongoTemplate.count(new Query(criteria), AuditLogDocument.class);
        if (total > MAX_EXPORT_ROWS) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "导出记录超过 " + MAX_EXPORT_ROWS + " 条，请缩小时间范围或增加筛选条件");
        }
        Query query = new Query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "operateTime"))
                .limit(MAX_EXPORT_ROWS);
        return mongoTemplate.find(query, AuditLogDocument.class).stream()
                .map(this::toIamLog)
                .toList();
    }

    /**
     * 获取用户历史。
     */
    @Override
    public Page<IamLog> getUserHistory(Long userId, Pageable pageable) {
        return queryLogs(pageable, userId, null, null, null, null);
    }

    /**
     * 生成下一个审计日志数值主键（供外部身份审计适配器复用）。
     */
    public long nextLogId() {
        Query query = new Query(Criteria.where("_id").is(SEQUENCE_ID));
        Update update = new Update().inc("seq", 1);
        AuditLogSequence sequence = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                AuditLogSequence.class);
        return sequence == null ? 0L : sequence.getSeq();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<IamLog> findBySystemAndDecisionAndRequestId(String systemCode,
                                                               String decisionId,
                                                               String requestId) {
        Query query = new Query(Criteria.where("systemCode").is(systemCode)
                .and("decisionId").is(decisionId)
                .and("requestId").is(requestId));
        return Optional.ofNullable(
                        mongoTemplate.findOne(query, AuditLogDocument.class))
                .map(this::toIamLog);
    }

    /**
     * 保存外部审计。
     */
    @Override
    public IamLog saveExternalAudit(IamLog entry) {
        AuditLogDocument document = new AuditLogDocument();
        document.setLogId(entry.getLogId() == null ? nextLogId() : entry.getLogId());
        document.setLogType(entry.getLogType());
        document.setUserId(entry.getUserId());
        document.setUsername(entry.getUsername());
        document.setAction(entry.getAction());
        document.setOperateTime(entry.getOperateTime());
        document.setSuccess(entry.getSuccess());
        document.setTarget(entry.getTarget());
        document.setIp(entry.getIp());
        document.setSystemCode(entry.getSystemCode());
        document.setDetail(entry.getDetail());
        document.setBeforeSnapshot(entry.getBeforeSnapshot());
        document.setAfterSnapshot(entry.getAfterSnapshot());
        document.setDecisionId(entry.getDecisionId());
        document.setRequestId(entry.getRequestId());
        return toIamLog(mongoTemplate.insert(document));
    }

    /**
     * 查找外部审计。
     */
    @Override
    public List<IamLog> findExternalAudits(String systemCode, String decisionId,
                                           Long actorId, LocalDateTime fromTime,
                                           LocalDateTime toTime) {
        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("systemCode").is(systemCode));
        conditions.add(Criteria.where("decisionId").is(decisionId));
        if (actorId != null) {
            conditions.add(Criteria.where("userId").is(actorId));
        }
        if (fromTime != null) {
            conditions.add(Criteria.where("operateTime").gte(fromTime));
        }
        if (toTime != null) {
            conditions.add(Criteria.where("operateTime").lte(toTime));
        }
        Query query = new Query(new Criteria().andOperator(
                conditions.toArray(new Criteria[0])))
                .with(Sort.by(Sort.Direction.DESC, "operateTime", "logId"));
        return mongoTemplate.find(query, AuditLogDocument.class).stream()
                .map(this::toIamLog)
                .toList();
    }

    /**
     * 构建并返回目标对象。
     */
    private Criteria buildCriteria(Long userId, String systemCode, String logType,
                                   String username, String action, Integer success,
                                   LocalDateTime startTime, LocalDateTime endTime) {
        String normalizedType = normalize(logType);
        if (normalizedType != null) {
            normalizedType = normalizedType.toUpperCase(Locale.ROOT);
            if (!LOG_TYPES.contains(normalizedType)) {
                throw new BusinessException(ErrorCode.PARAM_INVALID,
                        "日志类型必须为 ACTION 或 PERMISSION_CHANGE");
            }
        }
        if (success != null && success != 0 && success != 1) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "成功状态只能为 0 或 1");
        }
        if (startTime != null && endTime != null && startTime.isAfter(endTime)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "日志开始时间不能晚于结束时间");
        }
        List<Criteria> conditions = new ArrayList<>();
        if (userId != null) {
            conditions.add(Criteria.where("userId").is(userId));
        }
        String normalizedSystem = normalize(systemCode);
        if (normalizedSystem != null) {
            conditions.add(Criteria.where("systemCode").is(normalizedSystem));
        }
        if (normalizedType != null) {
            conditions.add(Criteria.where("logType").is(normalizedType));
        }
        String normalizedUsername = normalize(username);
        if (normalizedUsername != null) {
            conditions.add(Criteria.where("username")
                    .regex(Pattern.compile(Pattern.quote(normalizedUsername), Pattern.CASE_INSENSITIVE)));
        }
        String normalizedAction = normalize(action);
        if (normalizedAction != null) {
            conditions.add(Criteria.where("action")
                    .regex(Pattern.compile(Pattern.quote(normalizedAction), Pattern.CASE_INSENSITIVE)));
        }
        if (success != null) {
            conditions.add(Criteria.where("success").is(success));
        }
        if (startTime != null) {
            conditions.add(Criteria.where("operateTime").gte(startTime));
        }
        if (endTime != null) {
            conditions.add(Criteria.where("operateTime").lte(endTime));
        }
        return conditions.isEmpty()
                ? new Criteria()
                : new Criteria().andOperator(conditions.toArray(new Criteria[0]));
    }

    /**
     * 转换为iam日志。
     */
    private IamLog toIamLog(AuditLogDocument document) {
        IamLog entry = new IamLog();
        entry.setLogId(document.getLogId());
        entry.setLogType(document.getLogType());
        entry.setUserId(document.getUserId());
        entry.setUsername(document.getUsername());
        entry.setAction(document.getAction());
        entry.setOperateTime(document.getOperateTime());
        entry.setSuccess(document.getSuccess());
        entry.setTarget(document.getTarget());
        entry.setIp(document.getIp());
        entry.setSystemCode(document.getSystemCode());
        entry.setDetail(document.getDetail());
        entry.setBeforeSnapshot(document.getBeforeSnapshot());
        entry.setAfterSnapshot(document.getAfterSnapshot());
        entry.setDecisionId(document.getDecisionId());
        entry.setRequestId(document.getRequestId());
        return entry;
    }

    /**
     * 构建详情。
     */
    private String buildDetail(String detail, String errorMsg) {
        Map<String, String> map = new LinkedHashMap<>();
        if (detail != null && !detail.isBlank()) {
            map.put("detail", detail);
        }
        if (errorMsg != null && !errorMsg.isBlank()) {
            map.put("error", errorMsg);
        }
        return map.isEmpty() ? null : toJson(map);
    }

    /**
     * 转换为json。
     */
    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "日志快照序列化失败");
        }
    }

    /**
     * 规范化输入数据并返回统一形式。
     */
    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
