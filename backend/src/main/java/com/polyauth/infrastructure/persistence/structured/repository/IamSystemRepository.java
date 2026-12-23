/* 文件说明：IamSystem持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamSystem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * 接入子系统主数据 {@code iam_system} 的 Spring Data JPA 仓储。
 *
 * <p>主要用于按系统编码定位权限命名空间，以及开放 API 接入方认证时读取系统状态和
 * HMAC 密钥。系统编码是前端权限、API 目录和 JWT 目标系统之间的关联键。
 */
@Repository
public interface IamSystemRepository extends JpaRepository<IamSystem, Long> {
    /**
     * 执行 findBySystemCode 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamSystem> findBySystemCode(String systemCode);
}
