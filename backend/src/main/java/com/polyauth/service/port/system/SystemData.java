package com.polyauth.service.port.system;

import java.time.LocalDateTime;

/**
 * 子系统登记用例的共享返回模型。
 */
public interface SystemData {

    Long getId();

    String getSystemCode();

    String getSystemName();

    String getCallbackUrl();

    String getStatus();

    String getDescription();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
