package com.polyauth.service.port.permission;

import java.time.LocalDateTime;

/**
 * 前端菜单/按钮权限用例的共享返回模型。
 */
public interface PermissionData {

    Long getId();

    Long getSystemId();

    Long getParentId();

    String getPermissionCode();

    String getPermissionName();

    String getPermissionType();

    String getRoutePath();

    String getAction();

    Integer getSortNo();

    String getStatus();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
