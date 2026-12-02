package com.polyauth.service.port.account;

import java.time.LocalDateTime;

/**
 * 用户账号用例的共享返回模型。
 *
 * <p>端口只暴露业务字段，不暴露 JPA Entity；两套实现可以各自返回真实实体或快照，
 * 只要满足该只读契约即可。
 */
public interface UserAccountData {

    Long getId();

    String getUserNo();

    String getNameEnc();

    String getPhoneEnc();

    Long getOrgId();

    String getPost();

    String getAccountStatus();

    LocalDateTime getLeaveTime();

    LocalDateTime getLastLoginAt();

    Integer getIsDeleted();

    LocalDateTime getCreatedAt();

    LocalDateTime getUpdatedAt();
}
