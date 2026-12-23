/* 文件说明：SystemData 负责系统相关职责。 */

package com.polyauth.service.port.system;

import java.time.LocalDateTime;

/**
 * 子系统登记用例的共享返回模型。
 */
public interface SystemData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取系统编码。
     */
    String getSystemCode();

    /**
     * 获取系统名称。
     */
    String getSystemName();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getCallbackUrl();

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
}
