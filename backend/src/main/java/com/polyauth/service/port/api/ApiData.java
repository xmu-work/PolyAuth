/* 文件说明：ApiData 负责接口相关职责。 */

package com.polyauth.service.port.api;

import java.time.LocalDateTime;

/**
 * 后端 API 目录用例的共享返回模型。
 */
public interface ApiData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取系统标识。
     */
    Long getSystemId();

    /**
     * 获取权限标识。
     */
    Long getPermissionId();

    /**
     * 获取接口编码。
     */
    String getApiCode();

    /**
     * 获取接口名称。
     */
    String getApiName();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getApiPath();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getHttpMethod();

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
