/* 文件说明：声明 TokenSessionRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.TokenSession;

import java.time.Instant;
import java.util.Optional;

/**
 * 令牌会话仓储端口。
 */
public interface TokenSessionRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<TokenSession> findByTokenHash(String tokenHash);

    /**
     * 保存目标数据并返回持久化结果。
     */
    void save(TokenSession session);

    /**
     * 撤销目标对象已获得的权限、角色或会话。
     */
    void revokeAllForUser(Long userId, Instant now);
}
