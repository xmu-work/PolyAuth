/* 文件说明：声明 RoleExclusionRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.RoleExclusion;

import java.util.List;
import java.util.Optional;

/**
 * 角色互斥关系仓储端口。
 */
public interface RoleExclusionRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<RoleExclusion> findPair(Long firstRoleId, Long secondRoleId);

    /**
     * 查找符合条件的业务对象。
     */
    List<RoleExclusion> findByRole(Long roleId);

    /**
     * 保存目标数据并返回持久化结果。
     */
    RoleExclusion save(RoleExclusion exclusion);

    /**
     * 删除目标对象或解除对应关系。
     */
    void delete(Long exclusionId);
}
