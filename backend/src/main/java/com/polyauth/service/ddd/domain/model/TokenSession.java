/* 文件说明：定义令牌会话领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import java.time.Instant;

/**
 * 已签发令牌的服务端会话事实。
 */
public final class TokenSession {

    private final String tokenId;
    private final Long userId;
    private final String systemCode;
    private final String tokenHash;
    private final Instant issuedAt;
    private final Instant expireAt;
    private final boolean revoked;
    private final Instant revokedAt;
    private final String clientIp;
    private final Instant createdAt;

    /**
     * 创建 TokenSession 实例并完成对象初始化。
     */
    private TokenSession(String tokenId, Long userId, String systemCode, String tokenHash,
                         Instant issuedAt, Instant expireAt, boolean revoked,
                         Instant revokedAt, String clientIp, Instant createdAt) {
        this.tokenId = tokenId;
        this.userId = userId;
        this.systemCode = systemCode;
        this.tokenHash = tokenHash;
        this.issuedAt = issuedAt;
        this.expireAt = expireAt;
        this.revoked = revoked;
        this.revokedAt = revokedAt;
        this.clientIp = clientIp;
        this.createdAt = createdAt;
    }

    /**
     * 创建新的有效令牌会话。
     */
    public static TokenSession issue(String tokenId, Long userId, String systemCode,
                                     String tokenHash, Instant issuedAt, Instant expireAt,
                                     String clientIp) {
        return new TokenSession(tokenId, userId, systemCode, tokenHash, issuedAt, expireAt,
                false, null, clientIp, issuedAt);
    }

    /**
     * 从持久化事实恢复令牌会话。
     */
    public static TokenSession restore(String tokenId, Long userId, String systemCode,
                                       String tokenHash, Instant issuedAt, Instant expireAt,
                                       boolean revoked, Instant revokedAt,
                                       String clientIp, Instant createdAt) {
        return new TokenSession(tokenId, userId, systemCode, tokenHash, issuedAt, expireAt,
                revoked, revokedAt, clientIp, createdAt);
    }

    /**
     * 判断服务端会话在指定时刻是否仍有效。
     */
    public boolean isActive(Instant now) {
        return !revoked && expireAt.isAfter(now);
    }

    /**
     * 返回一个已吊销的令牌会话。
     */
    public TokenSession revoke(Instant now) {
        return new TokenSession(tokenId, userId, systemCode, tokenHash, issuedAt, expireAt,
                true, now, clientIp, createdAt);
    }

    /**
     * 封装与令牌标识相关的辅助处理能力。
     */
    public String tokenId() {
        return tokenId;
    }

    /**
     * 封装与用户标识相关的辅助处理能力。
     */
    public Long userId() {
        return userId;
    }

    /**
     * 封装与系统编码相关的辅助处理能力。
     */
    public String systemCode() {
        return systemCode;
    }

    /**
     * 封装与令牌hash相关的辅助处理能力。
     */
    public String tokenHash() {
        return tokenHash;
    }

    /**
     * 封装 issuedAt 对应的辅助计算、转换或状态操作。
     */
    public Instant issuedAt() {
        return issuedAt;
    }

    /**
     * 封装 expireAt 对应的辅助计算、转换或状态操作。
     */
    public Instant expireAt() {
        return expireAt;
    }

    /**
     * 撤销目标对象已获得的权限、角色或会话。
     */
    public boolean revoked() {
        return revoked;
    }

    /**
     * 撤销目标对象已获得的权限、角色或会话。
     */
    public Instant revokedAt() {
        return revokedAt;
    }

    /**
     * 封装 clientIp 对应的辅助计算、转换或状态操作。
     */
    public String clientIp() {
        return clientIp;
    }

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public Instant createdAt() {
        return createdAt;
    }
}
