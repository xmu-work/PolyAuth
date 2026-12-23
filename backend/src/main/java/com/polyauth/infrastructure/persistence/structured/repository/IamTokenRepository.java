/* 文件说明：IamToken持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JWT 服务端会话表 {@code iam_token} 的 Spring Data JPA 仓储。
 *
 * <p>令牌只以哈希形式保存。认证拦截器通过该仓储确认令牌未被吊销，
 * 登出、改密、账号停用和封存流程通过它吊销用户的全部有效令牌。
 */
@Repository
public interface IamTokenRepository extends JpaRepository<IamToken, String> {
    /**
     * 执行 findByTokenHash 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamToken> findByTokenHash(String tokenHash);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamToken> findByUserId(Long userId);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamToken> findByUserIdAndStatus(Long userId, String status);
}
