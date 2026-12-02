package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 角色用例的共享返回模型。
 */
public interface RoleData {

    Long getId();

    String getRoleCode();

    String getRoleName();

    String getRoleType();

    Long getParentId();

    String getStatus();

    String getDescription();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();

    Long getCreatedBy();

    Long getUpdatedBy();
}
