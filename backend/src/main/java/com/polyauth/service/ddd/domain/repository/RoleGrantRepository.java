/* 文件说明：声明 RoleGrantRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.RoleGrant;

import java.util.List;
import java.util.Optional;

/**
 * 用户角色授权仓储端口。
 */
public interface RoleGrantRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RoleGrant> findByUserIdAndRoleId(Long userId, Long roleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleGrant> findByUserId(Long userId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleGrant> findByRoleId(Long roleId);

    /**
     * 保存目标数据并返回持久化结果。
     */
    RoleGrant save(RoleGrant grant);
}
