/* 文件说明：OrganizationUseCase 负责组织相关职责。 */

package com.polyauth.service.port.organization;

import java.util.List;

/**
 * 组织机构用例契约。
 */
public interface OrganizationUseCase {

    /**
     * 创建组织。
     */
    OrganizationData createOrg(String orgCode, String orgName, String orgType, Integer orgLevel,
                               Long parentId, Integer sortNo);

    /**
     * 更新组织。
     */
    OrganizationData updateOrg(Long orgId, String orgName, Integer sortNo, Long leaderUserId,
                               String status, Long operatorId);

    /**
     * 获取组织树。
     */
    List<? extends OrganizationData> getOrgTree(Long rootId);

    /**
     * 获取组织。
     */
    OrganizationData getOrg(Long orgId);

    /**
     * 封装 moveOrg 对应的辅助计算、转换或状态操作。
     */
    OrganizationData moveOrg(Long orgId, Long newParentId);

    /**
     * 获取目标数据并返回给调用方。
     */
    List<? extends OrganizationData> getChildren(Long parentId);
}
