/* 文件说明：RoleGrantJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.RoleGrantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 用户角色授权 Spring Data JPA Repository。
 */
public interface RoleGrantJpaRepository extends JpaRepository<RoleGrantEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RoleGrantEntity> findByUserIdAndRoleId(Long userId, Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleGrantEntity> findByUserIdOrderByIdAsc(Long userId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleGrantEntity> findByRoleIdOrderByIdAsc(Long roleId);
}
