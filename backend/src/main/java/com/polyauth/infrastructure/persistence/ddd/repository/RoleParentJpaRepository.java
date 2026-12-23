/* 文件说明：RoleParentJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.RoleParentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 角色多继承边 Spring Data 仓储。
 */
@Repository
public interface RoleParentJpaRepository extends JpaRepository<RoleParentEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleParentEntity> findByRoleId(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleParentEntity> findByRoleIdIn(Collection<Long> roleIds);

    /**
     * 删除目标对象或解除对应关系。
     */
    void deleteByRoleId(Long roleId);

    /**
     * 删除目标对象或解除对应关系。
     */
    void deleteByParentId(Long parentId);
}
