package com.polyauth.service.port.api;

import java.time.LocalDateTime;

/**
 * 后端 API 目录用例的共享返回模型。
 */
public interface ApiData {

    Long getId();

    Long getSystemId();

    Long getPermissionId();

    String getApiCode();

    String getApiName();

    String getApiPath();

    String getHttpMethod();

    String getStatus();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
