/* 文件说明：角色持久化模型或仓储，负责数据库映射与查询能力。 */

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
 * 角色数据库模型，仅由基础设施层使用。
 */
@Entity
@Table(name = "iam_role")
public class RoleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_code", nullable = false, length = 64)
    private String roleCode;

    @Column(name = "role_name", nullable = false, length = 128)
    private String roleName;

    @Column(name = "role_type", nullable = false, length = 16)
    private String roleType;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "is_deleted", nullable = false)
    private Integer isDeleted;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "updated_by")
    private Long updatedBy;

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
     * 获取角色编码。
     */
    public String getRoleCode() {
        return roleCode;
    }

    /**
     * 设置角色编码。
     */
    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    /**
     * 获取角色名称。
     */
    public String getRoleName() {
        return roleName;
    }

    /**
     * 设置角色名称。
     */
    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    /**
     * 获取角色类型。
     */
    public String getRoleType() {
        return roleType;
    }

    /**
     * 设置角色类型。
     */
    public void setRoleType(String roleType) {
        this.roleType = roleType;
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
    public String getDescription() {
        return description;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setDescription(String description) {
        this.description = description;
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

    /**
     * 获取目标数据并返回给调用方。
     */
    public Long getUpdatedBy() {
        return updatedBy;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }
}
