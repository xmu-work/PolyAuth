/* 文件说明：定义用户账号领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

import java.time.LocalDateTime;

/**
 * 用户账号领域对象，承载登录可用状态。
 */
public final class UserAccount {

    private final Long id;
    private final String userNo;
    private final String passwordHash;
    private final String nameEnc;
    private final String nameHash;
    private final String phoneEnc;
    private final String phoneHash;
    private final Long orgId;
    private final String post;
    private final AccountStatus status;
    private final LocalDateTime leaveTime;
    private final LocalDateTime lastLoginAt;
    private final boolean deleted;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final Long version;
    private final Long createdBy;
    private final Long updatedBy;

    /**
     * 创建 UserAccount 实例并完成对象初始化。
     */
    private UserAccount(Long id, String userNo, String passwordHash, String nameEnc,
                        String nameHash, String phoneEnc, String phoneHash, Long orgId,
                        String post, AccountStatus status, LocalDateTime leaveTime,
                        LocalDateTime lastLoginAt, boolean deleted, LocalDateTime createdAt,
                        LocalDateTime updatedAt, Long version, Long createdBy, Long updatedBy) {
        this.id = id;
        this.userNo = userNo;
        this.passwordHash = passwordHash;
        this.nameEnc = nameEnc;
        this.nameHash = nameHash;
        this.phoneEnc = phoneEnc;
        this.phoneHash = phoneHash;
        this.orgId = orgId;
        this.post = post;
        this.status = status;
        this.leaveTime = leaveTime;
        this.lastLoginAt = lastLoginAt;
        this.deleted = deleted;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
    }

    /**
     * 从持久化事实恢复用户账号。
     */
    public static UserAccount restore(Long id, String userNo, String passwordHash,
                                      String nameEnc, AccountStatus status, boolean deleted,
                                      LocalDateTime createdAt, LocalDateTime updatedAt,
                                      Long version) {
        return restore(id, userNo, passwordHash, nameEnc, null, null, null, null,
                null, status, null, null, deleted, createdAt, updatedAt, version,
                null, null);
    }

    /**
     * 从完整持久化事实恢复用户账号。
     */
    public static UserAccount restore(Long id, String userNo, String passwordHash,
                                      String nameEnc, String nameHash, String phoneEnc,
                                      String phoneHash, Long orgId, String post,
                                      AccountStatus status, LocalDateTime leaveTime,
                                      LocalDateTime lastLoginAt, boolean deleted,
                                      LocalDateTime createdAt, LocalDateTime updatedAt,
                                      Long version, Long createdBy, Long updatedBy) {
        return new UserAccount(id, userNo, passwordHash, nameEnc, nameHash, phoneEnc,
                phoneHash, orgId, post, status, leaveTime, lastLoginAt, deleted,
                createdAt, updatedAt, version, createdBy, updatedBy);
    }

    /**
     * 创建正常状态的新账号。
     */
    public static UserAccount create(String userNo, String passwordHash, String nameEnc,
                                     String nameHash, String phoneEnc, String phoneHash,
                                     Long orgId, String post, Long operatorId,
                                     LocalDateTime now) {
        return new UserAccount(null, userNo, passwordHash, nameEnc, nameHash,
                phoneEnc, phoneHash, orgId, post, AccountStatus.NORMAL, null, null,
                false, now, now, 0L, operatorId, operatorId);
    }

    /**
     * 变更账号状态，已封存账号不允许再次变更。
     */
    public UserAccount changeStatus(AccountStatus target, Long operatorId,
                                    LocalDateTime now) {
        if (status == AccountStatus.SEALED) {
            throw new com.polyauth.service.ddd.domain.exception.DomainRuleException(
                    com.polyauth.service.ddd.domain.exception.DomainErrorCode.USER_ALREADY_SEALED,
                    "账号已封存");
        }
        LocalDateTime nextLeaveTime = target == AccountStatus.SEALED
                ? now : leaveTime;
        return new UserAccount(id, userNo, passwordHash, nameEnc, nameHash,
                phoneEnc, phoneHash, orgId, post, target, nextLeaveTime, lastLoginAt,
                deleted, createdAt, now, version, createdBy, operatorId);
    }

    /**
     * 调整账号所属组织和岗位。
     */
    public UserAccount transferTo(Long newOrgId, String newPost, Long operatorId,
                                  LocalDateTime now) {
        if (status == AccountStatus.SEALED) {
            throw new com.polyauth.service.ddd.domain.exception.DomainRuleException(
                    com.polyauth.service.ddd.domain.exception.DomainErrorCode.USER_ALREADY_SEALED,
                    "账号已封存");
        }
        return new UserAccount(id, userNo, passwordHash, nameEnc, nameHash,
                phoneEnc, phoneHash, newOrgId, newPost, status, leaveTime,
                lastLoginAt, deleted, createdAt, now, version, createdBy, operatorId);
    }

    /**
     * 更新密码哈希。
     */
    public UserAccount changePassword(String newPasswordHash, Long operatorId,
                                      LocalDateTime now) {
        return new UserAccount(id, userNo, newPasswordHash, nameEnc, nameHash,
                phoneEnc, phoneHash, orgId, post, status, leaveTime, lastLoginAt,
                deleted, createdAt, now, version, createdBy, operatorId);
    }

    /**
     * 记录最近登录时间。
     */
    public UserAccount recordLogin(LocalDateTime now) {
        return new UserAccount(id, userNo, passwordHash, nameEnc, nameHash,
                phoneEnc, phoneHash, orgId, post, status, leaveTime, now,
                deleted, createdAt, now, version, createdBy, updatedBy);
    }

    /**
     * 判断账号能否参与登录和授权判定。
     */
    public boolean canAuthenticate() {
        return !deleted && status == AccountStatus.NORMAL;
    }

    /**
     * 封装与标识相关的辅助处理能力。
     */
    public Long id() {
        return id;
    }

    /**
     * 封装 userNo 对应的辅助计算、转换或状态操作。
     */
    public String userNo() {
        return userNo;
    }

    /**
     * 封装与密码hash相关的辅助处理能力。
     */
    public String passwordHash() {
        return passwordHash;
    }

    /**
     * 封装 nameEnc 对应的辅助计算、转换或状态操作。
     */
    public String nameEnc() {
        return nameEnc;
    }

    /**
     * 封装与名称hash相关的辅助处理能力。
     */
    public String nameHash() {
        return nameHash;
    }

    /**
     * 封装 phoneEnc 对应的辅助计算、转换或状态操作。
     */
    public String phoneEnc() {
        return phoneEnc;
    }

    /**
     * 封装与电话hash相关的辅助处理能力。
     */
    public String phoneHash() {
        return phoneHash;
    }

    /**
     * 封装与组织标识相关的辅助处理能力。
     */
    public Long orgId() {
        return orgId;
    }

    /**
     * 封装 post 对应的辅助计算、转换或状态操作。
     */
    public String post() {
        return post;
    }

    /**
     * 封装与状态相关的辅助处理能力。
     */
    public AccountStatus status() {
        return status;
    }

    /**
     * 封装 leaveTime 对应的辅助计算、转换或状态操作。
     */
    public LocalDateTime leaveTime() {
        return leaveTime;
    }

    /**
     * 封装 lastLoginAt 对应的辅助计算、转换或状态操作。
     */
    public LocalDateTime lastLoginAt() {
        return lastLoginAt;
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

    /**
     * 创建新的业务对象并返回创建结果。
     */
    public Long createdBy() {
        return createdBy;
    }

    /**
     * 修改目标对象并返回更新后的结果。
     */
    public Long updatedBy() {
        return updatedBy;
    }
}
