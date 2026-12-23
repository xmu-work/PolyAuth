/* 文件说明：IamRoleParent持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamRoleParent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 角色多继承边仓储。
 */
@Repository
public interface IamRoleParentRepository extends JpaRepository<IamRoleParent, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    List<IamRoleParent> findByRoleId(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<IamRoleParent> findByRoleIdIn(Collection<Long> roleIds);

    /**
     * 删除目标对象或解除对应关系。
     */
    void deleteByRoleId(Long roleId);

    /**
     * 删除目标对象或解除对应关系。
     */
    void deleteByParentId(Long parentId);

    /**
     * 删除目标对象或解除对应关系。
     */
    void deleteByRoleIdIn(Collection<Long> roleIds);
}
