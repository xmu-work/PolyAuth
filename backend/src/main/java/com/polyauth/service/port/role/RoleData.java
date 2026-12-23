/* 文件说明：RoleData 负责角色相关职责。 */

package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 角色用例的共享返回模型。
 */
public interface RoleData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取角色编码。
     */
    String getRoleCode();

    /**
     * 获取角色名称。
     */
    String getRoleName();

    /**
     * 获取角色类型。
     */
    String getRoleType();

    /**
     * 获取上级标识。
     */
    Long getParentId();

    /**
     * 获取状态。
     */
    String getStatus();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getDescription();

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

    /**
     * 获取目标数据并返回给调用方。
     */
    Long getCreatedBy();

    /**
     * 获取目标数据并返回给调用方。
     */
    Long getUpdatedBy();
}
