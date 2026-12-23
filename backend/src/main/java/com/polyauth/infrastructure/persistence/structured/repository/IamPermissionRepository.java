/* 文件说明：IamPermission持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamPermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 前端菜单/按钮权限树 {@code iam_permission} 的 Spring Data JPA 仓储。
 *
 * <p>用于按系统定位权限码、读取权限树，并查询 {@code DATA_VIEW} 可隐式开放的全部
 * {@code action=VIEW} 权限。权限判定服务通过该仓储把前端权限与实际授权关联起来。
 */
@Repository
public interface IamPermissionRepository extends JpaRepository<IamPermission, Long> {
    /**
     * 执行 findBySystemIdAndPermissionCode 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamPermission> findBySystemIdAndPermissionCode(Long systemId, String permissionCode);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamPermission> findBySystemIdAndIsDeleted(Long systemId, Integer isDeleted);

    /**
     * 数据查看权限可浏览的只读权限：菜单和 action=VIEW 的按钮。
     */
    @Query("SELECT p.id FROM IamPermission p, IamSystem s "
            + "WHERE p.systemId = s.id AND s.systemCode = :systemCode "
            + "AND p.action = 'VIEW' AND p.status = 'ACTIVE' AND p.isDeleted = 0 "
            + "AND s.status = 'ACTIVE' AND s.isDeleted = 0")
    Set<Long> findViewPermissionIds(@Param("systemCode") String systemCode);
}
