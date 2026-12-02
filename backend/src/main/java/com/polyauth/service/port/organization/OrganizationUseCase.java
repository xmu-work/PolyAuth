package com.polyauth.service.port.organization;

import java.util.List;

/**
 * 组织机构用例契约。
 */
public interface OrganizationUseCase {

    OrganizationData createOrg(String orgCode, String orgName, String orgType, Integer orgLevel,
                               Long parentId, Integer sortNo);

    OrganizationData updateOrg(Long orgId, String orgName, Integer sortNo, Long leaderUserId,
                               String status, Long operatorId);

    List<? extends OrganizationData> getOrgTree(Long rootId);

    OrganizationData getOrg(Long orgId);

    OrganizationData moveOrg(Long orgId, Long newParentId);

    List<? extends OrganizationData> getChildren(Long parentId);
}
