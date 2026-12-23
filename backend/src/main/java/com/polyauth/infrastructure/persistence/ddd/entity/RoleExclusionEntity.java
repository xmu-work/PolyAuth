/* 文件说明：RoleExclusion持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 角色互斥关系数据库模型。
 */
@Entity
@Table(name = "iam_role_exclusion")
public class RoleExclusionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "excluded_role_id", nullable = false)
    private Long excludedRoleId;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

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
     * 获取目标数据并返回给调用方。
     */
    public Long getExcludedRoleId() {
        return excludedRoleId;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setExcludedRoleId(Long excludedRoleId) {
        this.excludedRoleId = excludedRoleId;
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
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
