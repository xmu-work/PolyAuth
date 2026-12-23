/* 文件说明：IamUserRole 属于基础设施实现，负责IamUserRole相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.persistence.structured.entity;

import com.polyauth.service.port.role.RoleGrantData;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户-角色绑定实体（iam_user_role）。
 *
 * <p>含临时授权有效期（effective_time / expire_time）。
 */
@Data
@Entity
@Table(name = "iam_user_role")
public class IamUserRole implements RoleGrantData {

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_EXPIRED = "EXPIRED";
    public static final String STATUS_REVOKED = "REVOKED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "effective_time")
    private LocalDateTime effectiveTime;

    /** 失效时间；NULL 表示长期 */
    @Column(name = "expire_time")
    private LocalDateTime expireTime;

    @Column(name = "grant_by")
    private Long grantBy;

    @Column(name = "grant_reason", length = 255)
    private String grantReason;

    /** ACTIVE / EXPIRED / REVOKED */
    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    /** 用户-角色关系 HMAC-SHA256 完整性签名 */
    @Column(name = "signature", length = 64)
    private String signature;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** 乐观锁版本号 */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
