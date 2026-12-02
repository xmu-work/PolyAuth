package com.polyauth.service.port.account;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 用户账号用例契约：结构化与 DDD 两套实现共享。
 *
 * <p>返回值使用端口模型，不向调用方暴露持久化实体。
 */
public interface AccountUseCase {

    UserAccountData createUser(String userNo, String password, String realName, String phone,
                               Long orgId, String post);

    Page<? extends UserAccountData> listUsers(Pageable pageable, Long orgId, String accountStatus);

    UserAccountData getUser(Long userId);

    UserAccountData changeStatus(Long userId, String targetStatus, String reason);

    UserAccountData changeStatus(Long userId, String targetStatus, String reason, Long operatorId);

    UserAccountData transferUser(Long userId, Long orgId, String post, Long operatorId);

    UserView toView(UserAccountData user);

    SensitiveUserView getSensitiveView(Long userId);
}
