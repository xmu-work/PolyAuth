/* 文件说明：声明 RolePermissionRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.OperationAction;
import com.polyauth.service.ddd.domain.model.RolePermissionGrant;

import java.util.Collection;
import java.util.List;

/**
 * 角色权限授予仓储端口。
 */
public interface RolePermissionRepository {

    /**
     * 查找符合条件的业务对象。
     */
    List<RolePermissionGrant> findByRoleId(Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RolePermissionGrant> findByRoleIds(Collection<Long> roleIds);

    /**
     * 绑定并返回处理结果。
     */
    void bind(Long roleId, Long permissionId, OperationAction allowedAction, Long operatorId);

    /**
     * 解绑并返回处理结果。
     */
    void unbind(Long roleId, Long permissionId);
}
