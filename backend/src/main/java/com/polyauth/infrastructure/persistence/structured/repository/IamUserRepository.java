/* 文件说明：IamUser持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 账号主数据 {@code iam_user} 的 Spring Data JPA 仓储。
 *
 * <p>支持按统一身份用户标识登录和查询，按组织或账号状态筛选用户，并通过手机号哈希做
 * 等值检索。角色、权限和统一身份相关服务都会读取用户状态参与授权判断。
 */
@Repository
public interface IamUserRepository extends JpaRepository<IamUser, Long> {
    /**
     * 执行 findByUserNo 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamUser> findByUserNo(String userNo);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamUser> findByOrgId(Long orgId);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamUser> findByAccountStatus(String accountStatus);
    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamUser> findByPhoneHash(String phoneHash);
}
