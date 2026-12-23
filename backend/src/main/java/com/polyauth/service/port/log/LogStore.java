/* 文件说明：LogStore 负责日志状态仓库相关职责。 */

package com.polyauth.service.port.log;

import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 审计日志存储端口。
 *
 * <p>{@code app.log-store=jpa} 时落 MySQL 的 {@code iam_log}；
 * {@code app.log-store=mongodb} 时由 Spring Data MongoDB 只追加存储。
 */
public interface LogStore {

    /**
     * 记录普通操作日志。
     */
    void record(Long userId, String username, String systemCode, String action,
                String target, String detail, String clientIp, boolean success,
                String errorMsg, String requestId);

    /**
     * 记录权限变更日志。
     */
    void recordPermissionChange(Long operatorId, String systemCode, String action,
                                String target, Object before, Object after,
                                String clientIp, String requestId);

    /**
     * 分页查询日志。
     */
    Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                           String logType, LocalDateTime startTime,
                           LocalDateTime endTime);

    /**
     * 带用户名、动作与成功状态的扩展查询。
     */
    Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                           String logType, String username, String action,
                           Integer success, LocalDateTime startTime,
                           LocalDateTime endTime);

    /**
     * 导出满足条件的日志。
     */
    List<IamLog> exportLogs(Long userId, String systemCode, String logType,
                            String username, String action, Integer success,
                            LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查询某个用户的历史日志。
     */
    Page<IamLog> getUserHistory(Long userId, Pageable pageable);

    /**
     * 按系统、决策标记与请求幂等键查询外部统一身份审计日志。
     */
    Optional<IamLog> findBySystemAndDecisionAndRequestId(String systemCode,
                                                         String decisionId,
                                                         String requestId);

    /**
     * 追加写入外部统一身份审计日志并返回带主键的记录。
     */
    IamLog saveExternalAudit(IamLog entry);

    /**
     * 按系统、决策标记、操作人与时间范围查询外部统一身份审计日志（按时间倒序）。
     */
    List<IamLog> findExternalAudits(String systemCode, String decisionId,
                                    Long actorId, LocalDateTime fromTime,
                                    LocalDateTime toTime);
}
