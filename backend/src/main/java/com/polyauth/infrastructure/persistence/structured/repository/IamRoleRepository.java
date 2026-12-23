/* 文件说明：IamRole持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.structured.repository;

import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 角色主数据 {@code iam_role} 的 Spring Data JPA 仓储。
 *
 * <p>用于查询角色编码、角色类型和直接子角色；权限判定会根据用户角色读取这里的
 * 角色状态，并结合角色继承边计算最终有效角色集合。
 */
@Repository
public interface IamRoleRepository extends JpaRepository<IamRole, Long> {
    /**
     * 执行 findByRoleCode 对应的辅助处理，并保持所在模块的状态一致。
     */
    Optional<IamRole> findByRoleCode(String roleCode);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamRole> findByRoleType(String roleType);
    /**
     * 查找符合条件的业务对象。
     */
    List<IamRole> findByParentId(Long parentId);
}
