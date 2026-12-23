/* 文件说明：JpaLogStore 属于基础设施实现，负责JpaLogStore相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.log;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import com.polyauth.infrastructure.persistence.structured.repository.IamLogRepository;
import com.polyauth.service.common.enums.ErrorCode;
import com.polyauth.service.common.exception.BusinessException;
import com.polyauth.service.port.log.LogStore;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * MySQL 审计日志存储（历史实现，保留为本地无 MongoDB 时的回退）。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnExpression(
        "'${app.log-store:mongodb}' == 'jpa' and '${app.backend-strategy:structured}' == 'structured'")
public class JpaLogStore implements LogStore {

    public static final String TYPE_ACTION = "ACTION";
    public static final String TYPE_PERMISSION_CHANGE = "PERMISSION_CHANGE";
    private static final Set<String> LOG_TYPES = Set.of(TYPE_ACTION, TYPE_PERMISSION_CHANGE);
    private static final int MAX_EXPORT_ROWS = 100_000;

    private final IamLogRepository logRepository;
    private final ObjectMapper objectMapper;

    /**
     * 封装与记录相关的辅助处理能力。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String username, String systemCode, String action,
                       String target, String detail, String clientIp, boolean success,
                       String errorMsg, String requestId) {
        IamLog entry = new IamLog();
        entry.setLogType(TYPE_ACTION);
        entry.setUserId(userId);
        entry.setUsername(username);
        entry.setSystemCode(systemCode);
        entry.setAction(action);
        entry.setTarget(target);
        entry.setDetail(buildDetail(detail, errorMsg));
        entry.setIp(clientIp);
        entry.setSuccess(success ? 1 : 0);
        entry.setRequestId(requestId);
        entry.setOperateTime(LocalDateTime.now());
        logRepository.save(entry);
    }

    /**
     * 封装与记录权限变更相关的辅助处理能力。
     */
    @Override
    @Transactional
    public void recordPermissionChange(Long operatorId, String systemCode, String action,
                                       String target, Object before, Object after,
                                       String clientIp, String requestId) {
        IamLog entry = new IamLog();
        entry.setLogType(TYPE_PERMISSION_CHANGE);
        entry.setUserId(operatorId);
        entry.setSystemCode(systemCode);
        entry.setAction(action);
        entry.setTarget(target);
        entry.setBeforeSnapshot(toJson(before));
        entry.setAfterSnapshot(toJson(after));
        entry.setIp(clientIp);
        entry.setSuccess(1);
        entry.setRequestId(requestId);
        entry.setOperateTime(LocalDateTime.now());
        logRepository.save(entry);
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
        return logRepository.findAll(buildSpecification(
                userId, systemCode, logType, username, action, success,
                startTime, endTime), pageable);
    }

    /**
     * 封装与导出日志相关的辅助处理能力。
     */
    @Override
    public List<IamLog> exportLogs(Long userId, String systemCode, String logType,
                                   String username, String action, Integer success,
                                   LocalDateTime startTime, LocalDateTime endTime) {
        Specification<IamLog> specification = buildSpecification(
                userId, systemCode, logType, username, action, success,
                startTime, endTime);
        Page<IamLog> firstPage = logRepository.findAll(specification,
                PageRequest.of(0, MAX_EXPORT_ROWS + 1,
                        Sort.by(Sort.Direction.DESC, "operateTime")));
        if (firstPage.getTotalElements() > MAX_EXPORT_ROWS) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "导出记录超过 " + MAX_EXPORT_ROWS + " 条，请缩小时间范围或增加筛选条件");
        }
        return firstPage.getContent();
    }

    /**
     * 获取用户历史。
     */
    @Override
    public Page<IamLog> getUserHistory(Long userId, Pageable pageable) {
        return logRepository.findByUserId(userId, pageable);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<IamLog> findBySystemAndDecisionAndRequestId(String systemCode,
                                                               String decisionId,
                                                               String requestId) {
        return logRepository.findFirstBySystemCodeAndDecisionIdAndRequestId(
                systemCode, decisionId, requestId);
    }

    /**
     * 保存外部审计。
     */
    @Override
    @Transactional
    public IamLog saveExternalAudit(IamLog entry) {
        return logRepository.save(entry);
    }

    /**
     * 查找外部审计。
     */
    @Override
    public List<IamLog> findExternalAudits(String systemCode, String decisionId,
                                           Long actorId, LocalDateTime fromTime,
                                           LocalDateTime toTime) {
        Specification<IamLog> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("systemCode"), systemCode));
            predicates.add(cb.equal(root.get("decisionId"), decisionId));
            if (actorId != null) {
                predicates.add(cb.equal(root.get("userId"), actorId));
            }
            if (fromTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("operateTime"), fromTime));
            }
            if (toTime != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("operateTime"), toTime));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return logRepository.findAll(specification,
                Sort.by(Sort.Direction.DESC, "operateTime", "logId"));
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
     * 构建并返回目标对象。
     */
    private Specification<IamLog> buildSpecification(
            Long userId, String systemCode, String logType, String username,
            String action, Integer success, LocalDateTime startTime,
            LocalDateTime endTime) {
        String typeCandidate = normalize(logType);
        final String normalizedType = typeCandidate == null
                ? null : typeCandidate.toUpperCase(Locale.ROOT);
        if (normalizedType != null && !LOG_TYPES.contains(normalizedType)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID,
                    "日志类型必须为 ACTION 或 PERMISSION_CHANGE");
        }
        if (success != null && success != 0 && success != 1) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "成功状态只能为 0 或 1");
        }
        if (startTime != null && endTime != null && startTime.isAfter(endTime)) {
            throw new BusinessException(ErrorCode.PARAM_INVALID, "日志开始时间不能晚于结束时间");
        }
        String normalizedSystem = normalize(systemCode);
        String normalizedUsername = normalize(username);
        String normalizedAction = normalize(action);
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (normalizedSystem != null) {
                predicates.add(cb.equal(root.get("systemCode"), normalizedSystem));
            }
            if (normalizedType != null) {
                predicates.add(cb.equal(root.get("logType"), normalizedType));
            }
            if (normalizedUsername != null) {
                predicates.add(cb.like(root.get("username"),
                        "%" + normalizedUsername + "%"));
            }
            if (normalizedAction != null) {
                predicates.add(cb.like(root.get("action"),
                        "%" + normalizedAction + "%"));
            }
            if (success != null) {
                predicates.add(cb.equal(root.get("success"), success));
            }
            if (startTime != null) {
                predicates.add(cb.greaterThanOrEqualTo(
                        root.get("operateTime"), startTime));
            }
            if (endTime != null) {
                predicates.add(cb.lessThanOrEqualTo(
                        root.get("operateTime"), endTime));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * 规范化输入数据并返回统一形式。
     */
    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
