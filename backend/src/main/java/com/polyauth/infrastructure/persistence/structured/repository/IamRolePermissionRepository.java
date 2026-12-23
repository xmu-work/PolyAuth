/* 文件说明：IamRolePermission持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 角色与前端权限绑定关系 {@code iam_role_permission} 的 JPA 仓储。
 *
 * <p>既保存角色授权关系，也为权限决策提供一次性联表查询，返回权限要求的操作、
 * 角色实际授予的操作以及权限是否满足系统和状态过滤条件。
 */
@Repository
public interface IamRolePermissionRepository extends JpaRepository<IamRolePermission, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    List<IamRolePermission> findByRoleId(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<IamRolePermission> findByRoleIdAndPermissionId(Long roleId, Long permissionId);

    /**
     * 一次查询取得“角色 → 前端权限”候选，并按系统、权限和角色状态过滤。
     */
    @Query("SELECT rp.permissionId AS permissionId, rp.allowedAction AS allowedAction, "
            + "p.action AS requiredAction "
            + "FROM IamRolePermission rp, IamPermission p, IamSystem s "
            + "WHERE rp.roleId IN :roleIds "
            + "AND p.id = rp.permissionId AND p.isDeleted = 0 AND p.status = 'ACTIVE' "
            + "AND s.id = p.systemId AND s.systemCode = :systemCode "
            + "AND s.isDeleted = 0 AND s.status = 'ACTIVE'")
    List<GrantedPermissionView> findGrantedPermissions(
            @Param("roleIds")
            Collection<Long> roleIds,
            @Param("systemCode")
            String systemCode);

    interface GrantedPermissionView {
        Long getPermissionId();
        String getAllowedAction();
        String getRequiredAction();
    }
}
