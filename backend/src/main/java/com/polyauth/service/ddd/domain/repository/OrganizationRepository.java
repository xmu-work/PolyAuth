/* 文件说明：声明 OrganizationRepository 领域仓储端口，为业务层提供领域对象存取能力。 */

package com.polyauth.service.ddd.domain.repository;

import com.polyauth.service.ddd.domain.model.Organization;

import java.util.List;
import java.util.Optional;

/**
 * 组织聚合仓储端口。
 */
public interface OrganizationRepository {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<Organization> findById(Long orgId);

    /**
     * 查找符合条件的业务对象。
     */
    Optional<Organization> findByCode(String orgCode);

    /**
     * 查找符合条件的业务对象。
     */
    List<Organization> findRoots();

    /**
     * 查找符合条件的业务对象。
     */
    List<Organization> findByParentId(Long parentId);

    /**
     * 查找符合条件的业务对象。
     */
    List<Organization> findByAncestorsPrefix(String prefix);

    /**
     * 保存目标数据并返回持久化结果。
     */
    Organization save(Organization organization);

    /**
     * 保存全部。
     */
    List<Organization> saveAll(List<Organization> organizations);
}
