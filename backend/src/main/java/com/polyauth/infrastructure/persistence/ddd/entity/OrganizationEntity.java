/* 文件说明：组织持久化模型或仓储，负责数据库映射与查询能力。 */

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
 * 组织节点数据库模型。
 */
@Entity
@Table(name = "iam_org")
public class OrganizationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "ancestors", nullable = false, length = 500)
    private String ancestors;

    @Column(name = "org_code", nullable = false, length = 64)
    private String orgCode;

    @Column(name = "org_name", nullable = false, length = 128)
    private String orgName;

    @Column(name = "org_type", nullable = false, length = 16)
    private String orgType;

    @Column(name = "org_level", nullable = false)
    private Integer orgLevel;

    @Column(name = "leader_user_id")
    private Long leaderUserId;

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
     * 获取目标数据并返回给调用方。
     */
    public String getAncestors() {
        return ancestors;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setAncestors(String ancestors) {
        this.ancestors = ancestors;
    }

    /**
     * 获取组织编码。
     */
    public String getOrgCode() {
        return orgCode;
    }

    /**
     * 设置组织编码。
     */
    public void setOrgCode(String orgCode) {
        this.orgCode = orgCode;
    }

    /**
     * 获取组织名称。
     */
    public String getOrgName() {
        return orgName;
    }

    /**
     * 设置组织名称。
     */
    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }

    /**
     * 获取组织类型。
     */
    public String getOrgType() {
        return orgType;
    }

    /**
     * 设置组织类型。
     */
    public void setOrgType(String orgType) {
        this.orgType = orgType;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Integer getOrgLevel() {
        return orgLevel;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setOrgLevel(Integer orgLevel) {
        this.orgLevel = orgLevel;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public Long getLeaderUserId() {
        return leaderUserId;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setLeaderUserId(Long leaderUserId) {
        this.leaderUserId = leaderUserId;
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
