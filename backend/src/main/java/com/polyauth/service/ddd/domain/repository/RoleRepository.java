/* 文件说明：声明 RoleRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.Role;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 角色聚合仓储端口。
 */
public interface RoleRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<Role> findById(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<Role> findByCode(String roleCode);

    /**
     * 查找全部。
     */
    List<Role> findAll();

    /**
     * 保存目标数据并返回持久化结果。
     */
    Role save(Role role);

    /**
     * 软删除角色并释放其继承边。
     */
    void delete(Long roleId, Long operatorId, LocalDateTime now);
}
