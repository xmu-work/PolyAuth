/* 文件说明：IamSystem 属于基础设施实现，负责IamSystem相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.structured.entity;

import com.polyauth.service.port.system.SystemData;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 业务接入系统实体（iam_system）。
 *
 * <p>18 套在跑业务系统登记。新增第 19 套系统时在此登记即可。
 */
@Data
@Entity
@Table(name = "iam_system")
public class IamSystem implements SystemData {

    public static final String STATUS_ACTIVE = "ACTIVE";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "system_code", nullable = false, length = 64)
    private String systemCode;

    @Column(name = "system_name", nullable = false, length = 128)
    private String systemName;

    @Column(name = "callback_url", length = 500)
    private String callbackUrl;

    @Column(name = "public_key", columnDefinition = "text")
    private String publicKey;

    /** 接入方签名密钥（HMAC），仅写入不序列化回显，避免泄露 */
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    @Column(name = "app_secret", length = 128)
    private String appSecret;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "is_deleted", nullable = false, columnDefinition = "tinyint")
    private Integer isDeleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** 乐观锁版本号 */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
