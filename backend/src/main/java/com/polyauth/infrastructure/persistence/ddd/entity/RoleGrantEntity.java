/* 文件说明：角色授权持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

/**
 * 用户角色授权数据库模型。
 */
@Entity
@Table(name = "iam_user_role")
public class RoleGrantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "effective_time")
    private LocalDateTime effectiveTime;

    @Column(name = "expire_time")
    private LocalDateTime expireTime;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "grant_by")
    private Long grantBy;

    @Column(name = "grant_reason", length = 255)
    private String grantReason;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "signature", length = 64)
    private String signature;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /**
     * 获取标识。
     */
    public Long getId() {
        return id;
    }

    /**
     * 设置标识。
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * 获取用户标识。
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置用户标识。
     */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /**
     * 获取角色标识。
     */
    public Long getRoleId() {
        return roleId;
    }

    /**
     * 设置角色标识。
     */
    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getEffectiveTime() {
        return effectiveTime;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setEffectiveTime(LocalDateTime effectiveTime) {
        this.effectiveTime = effectiveTime;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Long getGrantBy() {
        return grantBy;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setGrantBy(Long grantBy) {
        this.grantBy = grantBy;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getGrantReason() {
        return grantReason;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setGrantReason(String grantReason) {
        this.grantReason = grantReason;
    }

    /**
     * 获取状态。
     */
    public String getStatus() {
        return status;
    }

    /**
     * 设置状态。
     */
    public void setStatus(String status) {
        this.status = status;
    }

    /**
     * 获取签名。
     */
    public String getSignature() {
        return signature;
    }

    /**
     * 设置签名。
     */
    public void setSignature(String signature) {
        this.signature = signature;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Long getVersion() {
        return version;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setVersion(Long version) {
        this.version = version;
    }
}
