/* 文件说明：DddOrganizationService 将业务端口适配到对应实现，并完成边界数据转换。 */

package com.polyauth.service.ddd.adapter.organization;

import com.polyauth.infrastructure.persistence.structured.entity.IamOrg;
import com.polyauth.service.ddd.domain.model.Organization;
import com.polyauth.service.port.organization.OrganizationUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 组织机构用例的 DDD 实现适配器。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
public class DddOrganizationService implements OrganizationUseCase {

    private final com.polyauth.service.ddd.application.usecase.OrganizationUseCase useCase;

    /**
     * 创建组织。
     */
    @Override
    public IamOrg createOrg(String orgCode, String orgName, String orgType, Integer orgLevel,
                            Long parentId, Integer sortNo) {
        return toEntity(useCase.create(orgCode, orgName, orgType, orgLevel, parentId, sortNo, null));
    }

    /**
     * 更新组织。
     */
    @Override
    public IamOrg updateOrg(Long orgId, String orgName, Integer sortNo, Long leaderUserId,
                            String status, Long operatorId) {
        return toEntity(useCase.update(orgId, orgName, sortNo, leaderUserId, status, operatorId));
    }

    /**
     * 获取组织树。
     */
    @Override
    public List<IamOrg> getOrgTree(Long rootId) {
        return useCase.tree(rootId).stream().map(this::toEntity).toList();
    }

    /**
     * 获取组织。
     */
    @Override
    public IamOrg getOrg(Long orgId) {
        return toEntity(useCase.get(orgId));
    }

    /**
     * 封装 moveOrg 对应的辅助计算、转换或状态操作。
     */
    @Override
    public IamOrg moveOrg(Long orgId, Long newParentId) {
        return toEntity(useCase.move(orgId, newParentId, null));
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @Override
    public List<IamOrg> getChildren(Long parentId) {
        return useCase.children(parentId).stream().map(this::toEntity).toList();
    }

    /**
     * 转换为entity。
     */
    private IamOrg toEntity(Organization org) {
        IamOrg entity = new IamOrg();
        entity.setId(org.id());
        entity.setParentId(org.parentId());
        entity.setAncestors(org.ancestors());
        entity.setOrgCode(org.orgCode());
        entity.setOrgName(org.orgName());
        entity.setOrgType(org.orgType() == null ? null : org.orgType().name());
        entity.setOrgLevel(org.level());
        entity.setLeaderUserId(org.leaderUserId());
        entity.setSortNo(org.sortNo());
        entity.setStatus(org.status() == null ? null : org.status().name());
        entity.setIsDeleted(org.isDeleted() ? 1 : 0);
        entity.setCreatedAt(org.createdAt());
        entity.setUpdatedAt(org.updatedAt());
        entity.setVersion(org.version());
        entity.setCreatedBy(org.createdBy());
        entity.setUpdatedBy(org.updatedBy());
        return entity;
    }
}
