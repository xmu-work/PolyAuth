/* 文件说明：OrganizationData 负责组织相关职责。 */

package com.polyauth.service.port.organization;

import java.time.LocalDateTime;

/**
 * 组织机构用例的共享返回模型。
 */
public interface OrganizationData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取上级标识。
     */
    Long getParentId();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getAncestors();

    /**
     * 获取组织编码。
     */
    String getOrgCode();

    /**
     * 获取组织名称。
     */
    String getOrgName();

    /**
     * 获取组织类型。
     */
    String getOrgType();

    /**
     * 获取目标数据并返回给调用方。
     */
    Integer getOrgLevel();

    /**
     * 获取目标数据并返回给调用方。
     */
    Long getLeaderUserId();

    /**
     * 获取目标数据并返回给调用方。
     */
    Integer getSortNo();

    /**
     * 获取状态。
     */
    String getStatus();

    /**
     * 获取目标数据并返回给调用方。
     */
    Integer getIsDeleted();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getCreatedAt();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getUpdatedAt();
}
