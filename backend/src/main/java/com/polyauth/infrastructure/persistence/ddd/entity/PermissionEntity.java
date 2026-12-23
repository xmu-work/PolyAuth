/* 文件说明：权限持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 前端权限节点数据库模型。
 */
@Entity
@Table(name = "iam_permission")
public class PermissionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "system_id", nullable = false)
    private Long systemId;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "permission_code", nullable = false, length = 64)
    private String permissionCode;

    @Column(name = "permission_name", nullable = false, length = 128)
    private String permissionName;

    @Column(name = "permission_type", nullable = false, length = 16)
    private String permissionType;

    @Column(name = "route_path", length = 255)
    private String routePath;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "sort_no", nullable = false)
    private Integer sortNo;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "is_deleted", nullable = false)
    private Integer isDeleted;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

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
     * 获取系统标识。
     */
    public Long getSystemId() {
        return systemId;
    }

    /**
     * 设置系统标识。
     */
    public void setSystemId(Long systemId) {
        this.systemId = systemId;
    }

    /**
     * 获取上级标识。
     */
    public Long getParentId() {
        return parentId;
    }

    /**
     * 设置上级标识。
     */
    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    /**
     * 获取权限编码。
     */
    public String getPermissionCode() {
        return permissionCode;
    }

    /**
     * 设置权限编码。
     */
    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }

    /**
     * 获取权限名称。
     */
    public String getPermissionName() {
        return permissionName;
    }

    /**
     * 设置权限名称。
     */
    public void setPermissionName(String permissionName) {
        this.permissionName = permissionName;
    }

    /**
     * 获取权限类型。
     */
    public String getPermissionType() {
        return permissionType;
    }

    /**
     * 设置权限类型。
     */
    public void setPermissionType(String permissionType) {
        this.permissionType = permissionType;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getRoutePath() {
        return routePath;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setRoutePath(String routePath) {
        this.routePath = routePath;
    }

    /**
     * 获取操作。
     */
    public String getAction() {
        return action;
    }

    /**
     * 设置操作。
     */
    public void setAction(String action) {
        this.action = action;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Integer getSortNo() {
        return sortNo;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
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
     * 获取目标数据并返回给调用方。
     */
    public Integer getIsDeleted() {
        return isDeleted;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setIsDeleted(Integer isDeleted) {
        this.isDeleted = isDeleted;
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
}
