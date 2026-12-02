package com.polyauth.service.port.organization;

import java.time.LocalDateTime;

/**
 * 组织机构用例的共享返回模型。
 */
public interface OrganizationData {

    Long getId();

    Long getParentId();

    String getAncestors();

    String getOrgCode();

    String getOrgName();

    String getOrgType();

    Integer getOrgLevel();

    Long getLeaderUserId();

    Integer getSortNo();

    String getStatus();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
