/* 文件说明：MongoExternalAuditLogRepositoryAdapter 属于基础设施实现，负责MongoExternalAuditLogRepository相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.mongo;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.polyauth.service.ddd.domain.model.ExternalAuditRecord;
import com.polyauth.service.ddd.domain.repository.ExternalAuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 外部统一身份审计日志的 MongoDB 适配器。
 *
 * <p>与 JPA 版保持同一幂等键 {@code (systemCode, decisionId=EXT_AUDIT, requestId)}
 * 与同一 detail 打包格式。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${app.backend-strategy:structured}' == 'ddd' and '${app.log-store:mongodb}' == 'mongodb'")
public class MongoExternalAuditLogRepositoryAdapter implements ExternalAuditLogRepository {

    private static final String LOG_TYPE_ACTION = "ACTION";
    private static final String EXT_AUDIT_DECISION_ID = "EXT_AUDIT";
    private static final int MAX_LOG_TARGET_LENGTH = 255;
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final MongoTemplate mongoTemplate;
    private final MongoLogStore mongoLogStore;
    private final ObjectMapper objectMapper;

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<ExternalAuditRecord> findBySystemAndRequestId(String systemCode,
                                                                 String requestId) {
        Query query = new Query(Criteria.where("systemCode").is(systemCode)
                .and("decisionId").is(EXT_AUDIT_DECISION_ID)
                .and("requestId").is(requestId));
        return Optional.ofNullable(
                        mongoTemplate.findOne(query, AuditLogDocument.class))
                .map(this::toDomain);
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    public ExternalAuditRecord save(ExternalAuditRecord record, String clientIp) {
        AuditLogDocument document = new AuditLogDocument();
        document.setLogId(mongoLogStore.nextLogId());
        document.setLogType(LOG_TYPE_ACTION);
        document.setUserId(record.actorUserId());
        document.setUsername(record.actorUserNo());
        document.setAction(record.type());
        document.setOperateTime(record.operateTime());
        document.setSuccess(1);
        document.setTarget(truncateTarget(record.target()));
        document.setIp(clientIp);
        document.setSystemCode(record.systemCode());
        document.setDetail(serializeDetail(record));
        document.setBeforeSnapshot(toJsonOrNull(record.before()));
        document.setAfterSnapshot(toJsonOrNull(record.after()));
        document.setDecisionId(EXT_AUDIT_DECISION_ID);
        document.setRequestId(record.requestId());
        return toDomain(mongoTemplate.insert(document));
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<ExternalAuditRecord> findMatching(String systemCode, Long actorUserId,
                                                  LocalDateTime from, LocalDateTime to) {
        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("systemCode").is(systemCode));
        conditions.add(Criteria.where("decisionId").is(EXT_AUDIT_DECISION_ID));
        if (actorUserId != null) {
            conditions.add(Criteria.where("userId").is(actorUserId));
        }
        if (from != null) {
            conditions.add(Criteria.where("operateTime").gte(from));
        }
        if (to != null) {
            conditions.add(Criteria.where("operateTime").lte(to));
        }
        Query query = new Query(new Criteria().andOperator(
                conditions.toArray(new Criteria[0])))
                .with(Sort.by(Sort.Direction.DESC, "operateTime", "logId"));
        return mongoTemplate.find(query, AuditLogDocument.class).stream()
                .map(this::toDomain)
                .toList();
    }

    /**
     * 转换为domain。
     */
    private ExternalAuditRecord toDomain(AuditLogDocument document) {
        Map<String, Object> detail = parseJsonMap(document.getDetail());
        String fullTarget = stringValue(detail.get("target"));
        String resolvedTarget = fullTarget != null && !fullTarget.isBlank()
                ? fullTarget
                : document.getTarget();
        return new ExternalAuditRecord(
                document.getLogId(),
                document.getSystemCode(),
                document.getUserId(),
                document.getUsername(),
                document.getRequestId(),
                document.getAction(),
                stringValue(detail.get("objectType")),
                stringValue(detail.get("objectId")),
                resolvedTarget,
                parseJsonMap(document.getBeforeSnapshot()),
                parseJsonMap(document.getAfterSnapshot()),
                stringValue(detail.get("termId")),
                stringValue(detail.get("courseId")),
                stringValue(detail.get("classId")),
                document.getOperateTime());
    }

    /**
     * 封装 truncateTarget 对应的辅助计算、转换或状态操作。
     */
    private String truncateTarget(String target) {
        if (target == null) {
            return null;
        }
        return target.length() <= MAX_LOG_TARGET_LENGTH
                ? target
                : target.substring(0, MAX_LOG_TARGET_LENGTH);
    }

    /**
     * 序列化详情。
     */
    private String serializeDetail(ExternalAuditRecord record) {
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("objectType", record.objectType());
        detail.put("objectId", record.objectId());
        detail.put("target", record.target());
        detail.put("termId", record.termId());
        detail.put("courseId", record.courseId());
        detail.put("classId", record.classId());
        return toJsonOrNull(detail);
    }

    /**
     * 转换为jsonornull。
     */
    private String toJsonOrNull(Map<String, Object> value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("审计快照序列化失败", exception);
        }
    }

    /**
     * 解析输入内容并转换为结构化结果。
     */
    private Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, MAP_TYPE);
            return parsed == null ? Map.of() : parsed;
        } catch (JsonProcessingException exception) {
            return Map.of();
        }
    }

    /**
     * 封装 stringValue 对应的辅助计算、转换或状态操作。
     */
    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
