/* 文件说明：AuditLogSequence 属于基础设施实现，负责AuditLogSequence相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.mongo;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB 自增序列，用于生成审计日志的数值主键。
 */
@Data
@Document(collection = "iam_sequence")
public class AuditLogSequence {

    @Id
    private String id;

    private long seq;
}
