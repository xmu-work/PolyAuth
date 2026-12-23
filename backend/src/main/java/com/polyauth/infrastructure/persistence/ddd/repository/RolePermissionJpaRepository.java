/* 文件说明：RolePermissionJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.RolePermissionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 角色权限绑定 Spring Data JPA Repository。
 */
public interface RolePermissionJpaRepository extends JpaRepository<RolePermissionEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    List<RolePermissionEntity> findByRoleIdOrderByIdAsc(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RolePermissionEntity> findByRoleIdIn(Collection<Long> roleIds);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RolePermissionEntity> findByRoleIdAndPermissionId(Long roleId, Long permissionId);
}
