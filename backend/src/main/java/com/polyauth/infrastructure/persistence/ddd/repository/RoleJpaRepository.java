/* 文件说明：RoleJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 角色 Spring Data JPA Repository，仅由 Adapter 使用。
 */
public interface RoleJpaRepository extends JpaRepository<RoleEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RoleEntity> findByRoleCodeAndIsDeleted(String roleCode, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleEntity> findByIsDeletedOrderByIdAsc(Integer isDeleted);
}
