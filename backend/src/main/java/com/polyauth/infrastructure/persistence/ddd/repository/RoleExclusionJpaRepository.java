/* 文件说明：RoleExclusionJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.RoleExclusionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 角色互斥关系 Spring Data JPA Repository。
 */
public interface RoleExclusionJpaRepository
        extends JpaRepository<RoleExclusionEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RoleExclusionEntity> findByRoleIdAndExcludedRoleId(
            Long roleId, Long excludedRoleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleExclusionEntity> findByRoleIdOrExcludedRoleId(
            Long roleId, Long excludedRoleId);
}
