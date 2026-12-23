/* 文件说明：系统持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 业务系统数据库模型。
 */
@Entity
@Table(name = "iam_system")
public class SystemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "system_code", nullable = false, length = 64)
    private String systemCode;

    @Column(name = "system_name", nullable = false, length = 128)
    private String systemName;

    @Column(name = "callback_url", length = 500)
    private String callbackUrl;

    @Column(name = "app_secret", length = 128)
    private String appSecret;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "is_deleted", nullable = false)
    private Integer isDeleted;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @jakarta.persistence.Version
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
     * 获取系统编码。
     */
    public String getSystemCode() {
        return systemCode;
    }

    /**
     * 设置系统编码。
     */
    public void setSystemCode(String systemCode) {
        this.systemCode = systemCode;
    }

    /**
     * 获取系统名称。
     */
    public String getSystemName() {
        return systemName;
    }

    /**
     * 设置系统名称。
     */
    public void setSystemName(String systemName) {
        this.systemName = systemName;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getCallbackUrl() {
        return callbackUrl;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setCallbackUrl(String callbackUrl) {
        this.callbackUrl = callbackUrl;
    }

    /**
     * 获取应用密钥。
     */
    public String getAppSecret() {
        return appSecret;
    }

    /**
     * 设置应用密钥。
     */
    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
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
