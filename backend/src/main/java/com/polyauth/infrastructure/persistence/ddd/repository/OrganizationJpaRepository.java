/* 文件说明：OrganizationJpa持久化模型或仓储，负责数据库映射与查询能力。 */

package com.polyauth.infrastructure.persistence.ddd.repository;

import com.polyauth.infrastructure.persistence.ddd.entity.OrganizationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 组织节点 Spring Data JPA Repository。
 */
public interface OrganizationJpaRepository extends JpaRepository<OrganizationEntity, Long> {

    /**
     * 查找符合条件的业务对象。
     */
    Optional<OrganizationEntity> findByOrgCode(String orgCode);

    /**
     * 查找符合条件的业务对象。
     */
    List<OrganizationEntity> findByParentIdIsNullAndIsDeletedOrderBySortNoAscIdAsc(Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<OrganizationEntity> findByParentIdAndIsDeletedOrderBySortNoAscIdAsc(
            Long parentId, Integer isDeleted);

    /**
     * 查找符合条件的业务对象。
     */
    List<OrganizationEntity> findByAncestorsStartingWithAndIsDeleted(
            String prefix, Integer isDeleted);
}
