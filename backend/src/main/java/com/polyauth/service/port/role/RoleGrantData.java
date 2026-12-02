package com.polyauth.service.port.role;

import java.time.LocalDateTime;

/**
 * 用户角色授权用例的共享返回模型。
 */
public interface RoleGrantData {

    Long getId();

    Long getUserId();

    Long getRoleId();

    LocalDateTime getEffectiveTime();

    LocalDateTime getExpireTime();

    Long getGrantBy();

    String getGrantReason();

    String getStatus();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
