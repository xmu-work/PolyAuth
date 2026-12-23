/* 文件说明：令牌持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * 服务端令牌会话数据库模型。
 */
@Entity
@Table(name = "iam_token")
public class TokenEntity {

    @Id
    @Column(name = "token_id", length = 64)
    private String tokenId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "system_code", nullable = false, length = 64)
    private String systemCode;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "expire_at", nullable = false)
    private LocalDateTime expireAt;

    @Column(name = "revoked", nullable = false)
    private Integer revoked;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "client_ip", length = 64)
    private String clientIp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * 获取令牌标识。
     */
    public String getTokenId() {
        return tokenId;
    }

    /**
     * 设置令牌标识。
     */
    public void setTokenId(String tokenId) {
        this.tokenId = tokenId;
    }

    /**
     * 获取用户标识。
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * 设置用户标识。
     */
    public void setUserId(Long userId) {
        this.userId = userId;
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
     * 获取令牌计算哈希。
     */
    public String getTokenHash() {
        return tokenHash;
    }

    /**
     * 设置令牌计算哈希。
     */
    public void setTokenHash(String tokenHash) {
        this.tokenHash = tokenHash;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getIssuedAt() {
        return issuedAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setIssuedAt(LocalDateTime issuedAt) {
        this.issuedAt = issuedAt;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getExpireAt() {
        return expireAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setExpireAt(LocalDateTime expireAt) {
        this.expireAt = expireAt;
    }

    /**
     * 获取撤销。
     */
    public Integer getRevoked() {
        return revoked;
    }

    /**
     * 设置撤销。
     */
    public void setRevoked(Integer revoked) {
        this.revoked = revoked;
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    public LocalDateTime getRevokedAt() {
        return revokedAt;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setRevokedAt(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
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
    public String getClientIp() {
        return clientIp;
    }

    /**
     * 更新目标属性并保持状态一致。
     */
    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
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
