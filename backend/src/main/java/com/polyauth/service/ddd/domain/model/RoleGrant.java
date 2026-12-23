/* 文件说明：定义角色授权领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import com.polyauth.service.ddd.domain.exception.DomainErrorCode;
import com.polyauth.service.ddd.domain.exception.DomainRuleException;

import java.time.Instant;

/**
 * 用户角色授权聚合，维护有效期与回收状态。
 */
public final class RoleGrant {

    private Long id;
    private final Long userId;
    private final Long roleId;
    private final Instant effectiveTime;
    private final Instant expireTime;
    private final Long grantBy;
    private final String reason;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant revokedAt;
    private RoleGrantStatus status;
    private Long version;

    /**
     * 创建 RoleGrant 实例并完成对象初始化。
     */
    private RoleGrant(Long id, Long userId, Long roleId, Instant effectiveTime,
                      Instant expireTime, Long grantBy, String reason,
                      Instant createdAt, Instant updatedAt, Instant revokedAt,
                      RoleGrantStatus status, Long version) {
        this.id = id;
        this.userId = userId;
        this.roleId = roleId;
        this.effectiveTime = effectiveTime;
        this.expireTime = expireTime;
        this.grantBy = grantBy;
        this.reason = reason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.revokedAt = revokedAt;
        this.status = status;
        this.version = version;
    }

    /**
     * 创建一条有效角色授权。
     */
    public static RoleGrant grant(Long userId, Long roleId, Instant effectiveTime,
                                  Instant expireTime, Long grantBy, String reason,
                                  Instant now) {
        if (userId == null || roleId == null) {
            throw new DomainRuleException(
                    DomainErrorCode.INVALID_GRANT_PERIOD, "用户和角色不能为空");
        }
        Instant start = effectiveTime == null ? now : effectiveTime;
        if (expireTime != null && !expireTime.isAfter(start)) {
            throw new DomainRuleException(
                    DomainErrorCode.INVALID_GRANT_PERIOD, "失效时间必须晚于生效时间");
        }
        return new RoleGrant(null, userId, roleId, start, expireTime, grantBy, reason,
                now, now, null, RoleGrantStatus.ACTIVE, 0L);
    }

    /**
     * 从持久化事实恢复授权聚合。
     */
    public static RoleGrant restore(Long id, Long userId, Long roleId,
                                    Instant effectiveTime, Instant expireTime,
                                    Long grantBy, String reason, Instant createdAt,
                                    Instant updatedAt, Instant revokedAt,
                                    RoleGrantStatus status, Long version) {
        return new RoleGrant(id, userId, roleId, effectiveTime, expireTime, grantBy,
                reason, createdAt, updatedAt, revokedAt, status, version);
    }

    /**
     * 复用已回收的授权记录重新生效。
     */
    public RoleGrant reactivate(Instant effective, Instant expires,
                                Long operatorId, String grantReason,
                                Instant now) {
        if (expires != null && !expires.isAfter(effective)) {
            throw new DomainRuleException(
                    DomainErrorCode.INVALID_GRANT_PERIOD,
                    "失效时间必须晚于生效时间");
        }
        return new RoleGrant(id, userId, roleId, effective, expires, operatorId,
                grantReason, createdAt, now, null, RoleGrantStatus.ACTIVE, version);
    }

    /**
     * 判断授权在目标时刻是否生效。
     */
    public boolean isEffective(Instant now) {
        boolean started = effectiveTime == null || !effectiveTime.isAfter(now);
        boolean notExpired = expireTime == null || expireTime.isAfter(now);
        return status == RoleGrantStatus.ACTIVE && started && notExpired;
    }

    /**
     * 回收角色授权。
     */
    public void revoke(Instant now) {
        if (status == RoleGrantStatus.REVOKED) {
            throw new DomainRuleException(DomainErrorCode.GRANT_REVOKED, "角色授权已经回收");
        }
        this.status = RoleGrantStatus.REVOKED;
        this.revokedAt = now;
        this.updatedAt = now;
    }

    /**
     * 封装与标识相关的辅助处理能力。
     */
    public Long id() {
        return id;
    }

    /**
     * 封装与用户标识相关的辅助处理能力。
     */
    public Long userId() {
        return userId;
    }

    /**
     * 封装与角色标识相关的辅助处理能力。
     */
    public Long roleId() {
        return roleId;
    }

    /**
     * 封装 effectiveTime 对应的辅助计算、转换或状态操作。
     */
    public Instant effectiveTime() {
        return effectiveTime;
    }

    /**
     * 封装 expireTime 对应的辅助计算、转换或状态操作。
     */
    public Instant expireTime() {
        return expireTime;
    }

    /**
     * 向目标对象授予指定权限或角色。
     */
    public Long grantBy() {
        return grantBy;
    }

    /**
     * 封装 reason 对应的辅助计算、转换或状态操作。
     */
    public String reason() {
        return reason;
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public Instant createdAt() {
        return createdAt;
    }

    /**
     * 修改目标对象并返回更新后的结果。
     */
    public Instant updatedAt() {
        return updatedAt;
    }

    /**
     * 撤销目标对象已获得的权限、角色或会话。
     */
    public Instant revokedAt() {
        return revokedAt;
    }

    /**
     * 封装与状态相关的辅助处理能力。
     */
    public RoleGrantStatus status() {
        return status;
    }

    /**
     * 封装 version 对应的辅助计算、转换或状态操作。
     */
    public Long version() {
        return version;
    }
}
