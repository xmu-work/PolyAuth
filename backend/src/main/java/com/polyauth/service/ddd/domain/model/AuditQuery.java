/* 文件说明：定义审计查询领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import java.time.LocalDateTime;

/**
 * 审计日志筛选条件。
 */
public record AuditQuery(
        Long userId,
        String systemCode,
        String logType,
        String username,
        String action,
        Integer success,
        LocalDateTime startTime,
        LocalDateTime endTime) {
}
