/* 文件说明：PermissionData 负责权限相关职责。 */

package com.polyauth.service.port.permission;

import java.time.LocalDateTime;

/**
 * 前端菜单/按钮权限用例的共享返回模型。
 */
public interface PermissionData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取系统标识。
     */
    Long getSystemId();

    /**
     * 获取上级标识。
     */
    Long getParentId();

    /**
     * 获取权限编码。
     */
    String getPermissionCode();

    /**
     * 获取权限名称。
     */
    String getPermissionName();

    /**
     * 获取权限类型。
     */
    String getPermissionType();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getRoutePath();

    /**
     * 获取操作。
     */
    String getAction();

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
