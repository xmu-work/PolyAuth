/* 文件说明：角色权限持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 角色前端权限绑定数据库模型。
 */
@Entity
@Table(name = "iam_role_permission")
public class RolePermissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "permission_id", nullable = false)
    private Long permissionId;

    @Column(name = "allowed_action", nullable = false, length = 64)
    private String allowedAction;

    @Column(name = "signature", length = 64)
    private String signature;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by")
    private Long createdBy;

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
     * 获取权限标识。
     */
    public Long getPermissionId() {
        return permissionId;
    }

    /**
     * 设置权限标识。
     */
    public void setPermissionId(Long permissionId) {
        this.permissionId = permissionId;
    }

    /**
     * 获取允许操作。
     */
    public String getAllowedAction() {
        return allowedAction;
    }

    /**
     * 设置允许操作。
     */
    public void setAllowedAction(String allowedAction) {
        this.allowedAction = allowedAction;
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
    public Long getCreatedBy() {
        return createdBy;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }
}
