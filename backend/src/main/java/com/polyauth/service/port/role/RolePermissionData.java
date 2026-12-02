package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 角色-权限绑定用例的共享返回模型。
 */
public interface RolePermissionData {

    Long getId();

    Long getRoleId();

    Long getPermissionId();

    String getAllowedAction();

    LocalDateTime getCreatedAt();

    Long getCreatedBy();
}
