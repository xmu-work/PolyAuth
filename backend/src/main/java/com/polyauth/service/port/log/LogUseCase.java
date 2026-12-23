/* 文件说明：LogUseCase 负责日志相关职责。 */

package com.polyauth.service.port.log;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一审计日志用例契约。
 */
public interface LogUseCase {

    /**
     * 封装与记录相关的辅助处理能力。
     */
    void record(Long userId, String username, String systemCode, String action, String target,
                String detail, String clientIp, boolean success, String errorMsg, String requestId);

    /**
     * 封装与记录权限变更相关的辅助处理能力。
     */
    void recordPermissionChange(Long operatorId, String systemCode, String action,
                                String target, Object before, Object after,
                                String clientIp, String requestId);

    /**
     * 查询日志。
     */
    Page<? extends LogData> queryLogs(Pageable pageable, Long userId, String systemCode,
                                      String logType, LocalDateTime startTime,
                                      LocalDateTime endTime);

    /**
     * 查询日志。
     */
    Page<? extends LogData> queryLogs(Pageable pageable, Long userId, String systemCode,
                                      String logType, String username, String action,
                                      Integer success, LocalDateTime startTime,
                                      LocalDateTime endTime);

    /**
     * 封装与导出日志相关的辅助处理能力。
     */
    List<? extends LogData> exportLogs(Long userId, String systemCode, String logType,
                                       String username, String action, Integer success,
                                       LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 转换为csv。
     */
    String toCsv(List<? extends LogData> logs);

    /**
     * 获取用户历史。
     */
    Page<? extends LogData> getUserHistory(Long userId, Pageable pageable);
}
