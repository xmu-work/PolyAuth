/* 文件说明：TokenJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.TokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 令牌会话 Spring Data JPA Repository。
 */
public interface TokenJpaRepository extends JpaRepository<TokenEntity, String> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<TokenEntity> findByTokenHash(String tokenHash);

    /**
     * 查找符合条件的业务对象。
     */
    List<TokenEntity> findByUserIdAndStatus(Long userId, String status);
}
