/* 文件说明：用户账号持久化模型或仓储，负责数据库映射与查询能力。 */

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
 * 用户账号只读数据库模型。
 */
@Entity
@Table(name = "iam_user")
public class UserAccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_no", nullable = false, length = 32)
    private String userNo;

    @Column(name = "password_hash", nullable = false, length = 128)
    private String passwordHash;

    @Column(name = "name_enc", nullable = false, length = 512)
    private String nameEnc;

    @Column(name = "name_hash", length = 64)
    private String nameHash;

    @Column(name = "phone_enc", length = 512)
    private String phoneEnc;

    @Column(name = "phone_hash", length = 64)
    private String phoneHash;

    @Column(name = "org_id", nullable = false)
    private Long orgId;

    @Column(name = "post", length = 64)
    private String post;

    @Column(name = "account_status", nullable = false, length = 16)
    private String accountStatus;

    @Column(name = "leave_time")
    private LocalDateTime leaveTime;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "is_deleted", nullable = false)
    private Integer isDeleted;

    @Column(name = "signature", length = 64)
    private String signature;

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
     * 获取目标数据并返回给调用方。
     */
    public String getUserNo() {
        return userNo;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setUserNo(String userNo) {
        this.userNo = userNo;
    }

    /**
     * 获取密码计算哈希。
     */
    public String getPasswordHash() {
        return passwordHash;
    }

    /**
     * 设置密码计算哈希。
     */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getNameEnc() {
        return nameEnc;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setNameEnc(String nameEnc) {
        this.nameEnc = nameEnc;
    }

    /**
     * 获取名称计算哈希。
     */
    public String getNameHash() {
        return nameHash;
    }

    /**
     * 设置名称计算哈希。
     */
    public void setNameHash(String nameHash) {
        this.nameHash = nameHash;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getPhoneEnc() {
        return phoneEnc;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setPhoneEnc(String phoneEnc) {
        this.phoneEnc = phoneEnc;
    }

    /**
     * 获取电话计算哈希。
     */
    public String getPhoneHash() {
        return phoneHash;
    }

    /**
     * 设置电话计算哈希。
     */
    public void setPhoneHash(String phoneHash) {
        this.phoneHash = phoneHash;
    }

    /**
     * 获取组织标识。
     */
    public Long getOrgId() {
        return orgId;
    }

    /**
     * 设置组织标识。
     */
    public void setOrgId(Long orgId) {
        this.orgId = orgId;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getPost() {
        return post;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setPost(String post) {
        this.post = post;
    }

    /**
     * 获取账号状态。
     */
    public String getAccountStatus() {
        return accountStatus;
    }

    /**
     * 设置账号状态。
     */
    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getLeaveTime() {
        return leaveTime;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setLeaveTime(LocalDateTime leaveTime) {
        this.leaveTime = leaveTime;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getLastLoginAt() {
        return lastLoginAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setLastLoginAt(LocalDateTime lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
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
