/* 文件说明：日志业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.log;

import com.polyauth.infrastructure.persistence.structured.entity.IamLog;
import com.polyauth.service.port.log.LogData;
import com.polyauth.service.port.log.LogStore;
import com.polyauth.service.port.log.LogUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 统一日志服务（结构化后端）。
 *
 * <p>普通操作审计和权限变更日志通过 {@link LogStore} 端口写入：
 * 生产默认 MongoDB，本地无 Mongo 时可切换 JPA。CSV 导出格式与两端契约保持一致。
 */
@RequiredArgsConstructor
@Service
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
public class LogService implements LogUseCase {

    public static final String TYPE_ACTION = "ACTION";
    public static final String TYPE_PERMISSION_CHANGE = "PERMISSION_CHANGE";

    private final LogStore logStore;

    /**
     * 记录普通请求操作日志。
     */
    public void record(Long userId, String username, String systemCode, String action,
                       String target, String detail, String clientIp, boolean success,
                       String errorMsg, String requestId) {
        logStore.record(userId, username, systemCode, action, target, detail,
                clientIp, success, errorMsg, requestId);
    }

    /**
     * 记录权限变更日志，保存前后快照。
     */
    public void recordPermissionChange(Long operatorId, String systemCode, String action,
                                       String target, Object before, Object after,
                                       String clientIp, String requestId) {
        logStore.recordPermissionChange(operatorId, systemCode, action, target,
                before, after, clientIp, requestId);
    }

    /**
     * 查询统一日志。
     */
    public Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                                  String logType, LocalDateTime startTime,
                                  LocalDateTime endTime) {
        return logStore.queryLogs(pageable, userId, systemCode, logType,
                startTime, endTime);
    }

    /**
     * 带用户名、动作和成功状态的扩展查询。
     */
    public Page<IamLog> queryLogs(Pageable pageable, Long userId, String systemCode,
                                  String logType, String username, String action,
                                  Integer success, LocalDateTime startTime,
                                  LocalDateTime endTime) {
        return logStore.queryLogs(pageable, userId, systemCode, logType, username,
                action, success, startTime, endTime);
    }

    /**
     * 导出满足条件的审计日志。
     */
    public List<IamLog> exportLogs(Long userId, String systemCode, String logType,
                                   String username, String action, Integer success,
                                   LocalDateTime startTime, LocalDateTime endTime) {
        return logStore.exportLogs(userId, systemCode, logType, username, action,
                success, startTime, endTime);
    }

    /**
     * 获取用户历史。
     */
    public Page<IamLog> getUserHistory(Long userId, Pageable pageable) {
        return logStore.getUserHistory(userId, pageable);
    }

    /**
     * 将审计日志转换为防 CSV 公式注入的 CSV 文本。
     */
    public String toCsv(List<? extends LogData> logs) {
        StringBuilder csv = new StringBuilder();
        csv.append("logId,logType,operateTime,userId,username,action,success,target,ip,systemCode,")
                .append("detail,beforeSnapshot,afterSnapshot,decisionId,requestId\r\n");
        for (LogData entry : logs) {
            csv.append(escapeCsv(entry.getLogId()))
                    .append(',').append(escapeCsv(entry.getLogType()))
                    .append(',').append(escapeCsv(entry.getOperateTime()))
                    .append(',').append(escapeCsv(entry.getUserId()))
                    .append(',').append(escapeCsv(entry.getUsername()))
                    .append(',').append(escapeCsv(entry.getAction()))
                    .append(',').append(escapeCsv(entry.getSuccess()))
                    .append(',').append(escapeCsv(entry.getTarget()))
                    .append(',').append(escapeCsv(entry.getIp()))
                    .append(',').append(escapeCsv(entry.getSystemCode()))
                    .append(',').append(escapeCsv(entry.getDetail()))
                    .append(',').append(escapeCsv(entry.getBeforeSnapshot()))
                    .append(',').append(escapeCsv(entry.getAfterSnapshot()))
                    .append(',').append(escapeCsv(entry.getDecisionId()))
                    .append(',').append(escapeCsv(entry.getRequestId()))
                    .append("\r\n");
        }
        return csv.toString();
    }

    /**
     * 对 CSV 单元格进行公式注入防护与 RFC 4180 转义。
     */
    private String escapeCsv(Object value) {
        if (value == null) {
            return "\"\"";
        }
        String text = String.valueOf(value);
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
