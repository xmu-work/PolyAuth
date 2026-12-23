/* 文件说明：JpaOrganizationRepositoryAdapter 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.infrastructure.persistence.ddd.adapter;

import com.polyauth.service.ddd.domain.model.Organization;
import com.polyauth.service.ddd.domain.repository.OrganizationRepository;
import com.polyauth.infrastructure.persistence.ddd.mapper.OrganizationMapper;
import com.polyauth.infrastructure.persistence.ddd.repository.OrganizationJpaRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 组织聚合仓储端口的 JPA 适配器。
 */
@Repository
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class JpaOrganizationRepositoryAdapter implements OrganizationRepository {

    private final OrganizationJpaRepository repository;

    /**
     * 注入组织 Spring Data Repository。
     */
    public JpaOrganizationRepositoryAdapter(OrganizationJpaRepository repository) {
        this.repository = repository;
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<Organization> findById(Long orgId) {
        return repository.findById(orgId).map(OrganizationMapper::toDomain);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public Optional<Organization> findByCode(String orgCode) {
        return repository.findByOrgCode(orgCode).map(OrganizationMapper::toDomain);
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<Organization> findRoots() {
        return repository.findByParentIdIsNullAndIsDeletedOrderBySortNoAscIdAsc(0)
                .stream().map(OrganizationMapper::toDomain).toList();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<Organization> findByParentId(Long parentId) {
        return repository.findByParentIdAndIsDeletedOrderBySortNoAscIdAsc(parentId, 0)
                .stream().map(OrganizationMapper::toDomain).toList();
    }

    /**
     * 查找符合条件的业务对象。
     */
    @Override
    public List<Organization> findByAncestorsPrefix(String prefix) {
        return repository.findByAncestorsStartingWithAndIsDeleted(prefix, 0)
                .stream().map(OrganizationMapper::toDomain).toList();
    }

    /**
     * 保存目标数据并返回持久化结果。
     */
    @Override
    public Organization save(Organization organization) {
        return OrganizationMapper.toDomain(
                repository.save(OrganizationMapper.toEntity(organization)));
    }

    /**
     * 保存全部。
     */
    @Override
    public List<Organization> saveAll(List<Organization> organizations) {
        return repository.saveAll(organizations.stream()
                        .map(OrganizationMapper::toEntity)
                        .toList())
                .stream().map(OrganizationMapper::toDomain).toList();
    }
}
