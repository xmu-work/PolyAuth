/* 文件说明：声明 PermissionAdministrationRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.PermissionNode;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 权限节点管理仓储端口。
 */
public interface PermissionAdministrationRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<PermissionNode> findById(Long permissionId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<PermissionNode> findBySystemAndCode(Long systemId, String code);

    /**
     * 查找符合条件的业务对象。
     */
    List<PermissionNode> findByIds(Collection<Long> permissionIds);

    /**
     * 查找符合条件的业务对象。
     */
    List<PermissionNode> findBySystem(Long systemId);

    /**
     * 保存目标数据并返回持久化结果。
     */
    PermissionNode save(PermissionNode permission);
}
