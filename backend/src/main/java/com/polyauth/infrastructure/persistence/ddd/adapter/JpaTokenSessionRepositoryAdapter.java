/* 文件说明：JpaTokenSessionRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.TokenSession;
import com.polyauth.service.ddd.domain.repository.TokenSessionRepository;
import com.polyauth.infrastructure.persistence.ddd.mapper.TokenSessionMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.TokenJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

/**
 * 令牌会话领域端口的 JPA 适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaTokenSessionRepositoryAdapter implements TokenSessionRepository {

    private final TokenJpaRepository repository;

    /**
     * 注入令牌 Spring Data Repository。
     */
    public JpaTokenSessionRepositoryAdapter(TokenJpaRepository repository) {
        this.repository = repository;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<TokenSession> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(TokenSessionMapper::toDomain);
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    public void save(TokenSession session) {
        repository.save(TokenSessionMapper.toEntity(session));
    }

    /**
     * 撤销目标对象已获得的权限、角色或会话。
     */
    @Override
    public void revokeAllForUser(Long userId, Instant now) {
        repository.findByUserIdAndStatus(userId, "ACTIVE").forEach(entity -> {
            entity.setRevoked(1);
            entity.setStatus("REVOKED");
            entity.setRevokedAt(LocalDateTime.ofInstant(
                    now, ZoneId.of("Asia/Shanghai")));
            repository.save(entity);
        });
    }
}
