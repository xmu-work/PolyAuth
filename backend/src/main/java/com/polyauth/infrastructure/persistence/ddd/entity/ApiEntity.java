/* 文件说明：接口持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 后端 API 目录数据库模型。
 */
@Entity
@Table(name = "iam_api")
public class ApiEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "system_id", nullable = false)
    private Long systemId;

    @Column(name = "permission_id")
    private Long permissionId;

    @Column(name = "api_code", nullable = false, length = 64)
    private String apiCode;

    @Column(name = "api_name", nullable = false, length = 128)
    private String apiName;

    @Column(name = "api_path", nullable = false, length = 255)
    private String apiPath;

    @Column(name = "http_method", nullable = false, length = 16)
    private String httpMethod;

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
     * 获取接口编码。
     */
    public String getApiCode() {
        return apiCode;
    }

    /**
     * 设置接口编码。
     */
    public void setApiCode(String apiCode) {
        this.apiCode = apiCode;
    }

    /**
     * 获取接口名称。
     */
    public String getApiName() {
        return apiName;
    }

    /**
     * 设置接口名称。
     */
    public void setApiName(String apiName) {
        this.apiName = apiName;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getApiPath() {
        return apiPath;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setApiPath(String apiPath) {
        this.apiPath = apiPath;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public String getHttpMethod() {
        return httpMethod;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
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
