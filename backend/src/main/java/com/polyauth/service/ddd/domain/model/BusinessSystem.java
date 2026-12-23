/* 文件说明：定义业务系统领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import com.polyauth.service.ddd.domain.exception.DomainErrorCode;
import com.polyauth.service.ddd.domain.exception.DomainRuleException;

import java.time.LocalDateTime;

/**
 * 接入业务系统聚合根。
 */
public final class BusinessSystem {

    private final Long id;
    private final String systemCode;
    private final String systemName;
    private final String callbackUrl;
    private final String appSecret;
    private final String status;
    private final String description;
    private final boolean deleted;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final Long version;

    /**
     * 创建 BusinessSystem 实例并完成对象初始化。
     */
    private BusinessSystem(Long id, String systemCode, String systemName,
                           String callbackUrl, String appSecret,
                           String status, String description,
                           boolean deleted, LocalDateTime createdAt,
                           LocalDateTime updatedAt, Long version) {
        this.id = id;
        this.systemCode = systemCode;
        this.systemName = systemName;
        this.callbackUrl = callbackUrl;
        this.appSecret = appSecret;
        this.status = status;
        this.description = description;
        this.deleted = deleted;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    /**
     * 登记启用中的业务系统。
     */
    public static BusinessSystem create(String code, String name, String description,
                                        LocalDateTime now) {
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new DomainRuleException(
                    DomainErrorCode.PERMISSION_INVALID,
                    "系统编码和名称不能为空");
        }
        return new BusinessSystem(null, code.trim(), name.trim(), null,
                null, "ACTIVE", description, false, now, now, 0L);
    }

    /**
     * 从持久化事实恢复业务系统。
     */
    public static BusinessSystem restore(Long id, String code, String name,
                                         String callbackUrl, String appSecret, String status,
                                         String description, boolean deleted,
                                         LocalDateTime createdAt,
                                         LocalDateTime updatedAt, Long version) {
        return new BusinessSystem(id, code, name, callbackUrl, appSecret, status,
                description, deleted, createdAt, updatedAt, version);
    }

    /**
     * 判断有效条件是否成立。
     */
    public boolean isActive() {
        return !deleted && "ACTIVE".equals(status);
    }

    /**
     * 封装与标识相关的辅助处理能力。
     */
    public Long id() {
        return id;
    }

    /**
     * 封装与系统编码相关的辅助处理能力。
     */
    public String systemCode() {
        return systemCode;
    }

    /**
     * 封装与系统名称相关的辅助处理能力。
     */
    public String systemName() {
        return systemName;
    }

    /**
     * 封装 callbackUrl 对应的辅助计算、转换或状态操作。
     */
    public String callbackUrl() {
        return callbackUrl;
    }

    /**
     * 封装与应用密钥相关的辅助处理能力。
     */
    public String appSecret() {
        return appSecret;
    }

    /**
     * 封装与状态相关的辅助处理能力。
     */
    public String status() {
        return status;
    }

    /**
     * 封装 description 对应的辅助计算、转换或状态操作。
     */
    public String description() {
        return description;
    }

    /**
     * 删除目标对象或解除对应关系。
     */
    public boolean deleted() {
        return deleted;
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public LocalDateTime createdAt() {
        return createdAt;
    }

    /**
     * 修改目标对象并返回更新后的结果。
     */
    public LocalDateTime updatedAt() {
        return updatedAt;
    }

    /**
     * 封装 version 对应的辅助计算、转换或状态操作。
     */
    public Long version() {
        return version;
    }
}
