/* 文件说明：AuditLogDocument 属于基础设施实现，负责AuditLogDocument相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.mongo;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * MongoDB 审计日志文档。
 *
 * <p>只追加，不提供更新或删除接口；{@code logId} 由独立计数器生成，
 * 保持与 MySQL 版 {@code iam_log} 相同的外部契约。
 */
@Data
@Document(collection = "iam_log")
public class AuditLogDocument {

    @Id
    private String id;

    @Indexed(unique = true)
    private Long logId;

    @Indexed
    private String logType;

    @Indexed
    private Long userId;

    private String username;

    private String action;

    @Indexed
    private LocalDateTime operateTime;

    private Integer success;

    private String target;

    private String ip;

    @Indexed
    private String systemCode;

    private String detail;

    private String beforeSnapshot;

    private String afterSnapshot;

    private String decisionId;

    @Indexed
    private String requestId;
}
