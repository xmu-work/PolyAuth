/* 文件说明：RoleGrantData 负责角色授权相关职责。 */

package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 用户角色授权用例的共享返回模型。
 */
public interface RoleGrantData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取用户标识。
     */
    Long getUserId();

    /**
     * 获取角色标识。
     */
    Long getRoleId();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getEffectiveTime();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getExpireTime();

    /**
     * 获取目标数据并返回给调用方。
     */
    Long getGrantBy();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getGrantReason();

    /**
     * 获取状态。
     */
    String getStatus();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getCreatedAt();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getUpdatedAt();
}
