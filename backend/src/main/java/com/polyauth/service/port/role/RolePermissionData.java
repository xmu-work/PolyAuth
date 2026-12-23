/* 文件说明：RolePermissionData 负责角色权限相关职责。 */

package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 角色-权限绑定用例的共享返回模型。
 */
public interface RolePermissionData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取角色标识。
     */
    Long getRoleId();

    /**
     * 获取权限标识。
     */
    Long getPermissionId();

    /**
     * 获取允许操作。
     */
    String getAllowedAction();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getCreatedAt();

    /**
     * 获取目标数据并返回给调用方。
     */
    Long getCreatedBy();
}
