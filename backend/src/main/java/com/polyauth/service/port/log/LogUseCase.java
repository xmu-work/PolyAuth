package com.polyauth.service.port.log;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一审计日志用例契约。
 */
public interface LogUseCase {

    void record(Long userId, String username, String systemCode, String action, String target,
                String detail, String clientIp, boolean success, String errorMsg, String requestId);

    void recordPermissionChange(Long operatorId, String systemCode, String action,
                                String target, Object before, Object after,
                                String clientIp, String requestId);

    Page<? extends LogData> queryLogs(Pageable pageable, Long userId, String systemCode,
                                      String logType, LocalDateTime startTime,
                                      LocalDateTime endTime);

    Page<? extends LogData> queryLogs(Pageable pageable, Long userId, String systemCode,
                                      String logType, String username, String action,
                                      Integer success, LocalDateTime startTime,
                                      LocalDateTime endTime);

    List<? extends LogData> exportLogs(Long userId, String systemCode, String logType,
                                       String username, String action, Integer success,
                                       LocalDateTime startTime, LocalDateTime endTime);

    String toCsv(List<? extends LogData> logs);

    Page<? extends LogData> getUserHistory(Long userId, Pageable pageable);
}
