/* 文件说明：IamUserRole持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

/**
 * 用户角色授权表 {@code iam_user_role} 的 Spring Data JPA 仓储。
 *
 * <p>保存用户与角色的直接授权、生效和失效时间、回收状态以及授予人。
 * 权限决策从这里读取有效角色，授权管理使用它检查重复授权、角色互斥和过期回收。
 */
@Repository
public interface IamUserRoleRepository extends JpaRepository<IamUserRole, Long> {
    /**
     * 执行 findByUserId 对应的辅助处理，并保持所在模块的状态一致。
     */
    List<IamUserRole> findByUserId(Long userId);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamUserRole> findByRoleId(Long roleId);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamUserRole> findByUserIdAndStatus(Long userId, String status);
    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamUserRole> findByUserIdAndRoleId(Long userId, Long roleId);

    /**
     * 查询同时拥有两个有效角色的用户，用于互斥关系配置前的一致性校验。
     */
    @Query("SELECT DISTINCT currentGrant.userId FROM IamUserRole currentGrant, "
            + "IamUserRole peerGrant "
            + "WHERE currentGrant.userId = peerGrant.userId "
            + "AND currentGrant.roleId = :roleId AND peerGrant.roleId = :excludedRoleId "
            + "AND currentGrant.status = 'ACTIVE' AND peerGrant.status = 'ACTIVE'")
    List<Long> findUserIdsWithBothActiveRoles(
            @Param("roleId")
            Long roleId,
            @Param("excludedRoleId")
            Long excludedRoleId);

    /**
     * 查询指定状态下已经到期的用户角色授权。
     */
    List<IamUserRole> findByStatusAndExpireTimeBefore(String status, LocalDateTime now);
}
