/* 文件说明：AccountUseCase 负责账号相关职责。 */

package com.polyauth.service.port.account;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 用户账号用例契约：结构化与 DDD 两套实现共享。
 *
 * <p>返回值使用端口模型，不向调用方暴露持久化实体。
 */
public interface AccountUseCase {

    /**
     * 创建用户。
     */
    UserAccountData createUser(String userNo, String password, String realName, String phone,
                               Long orgId, String post);

    /**
     * 查询用户。
     */
    Page<? extends UserAccountData> listUsers(Pageable pageable, Long orgId, String accountStatus);

    /**
     * 按组织、账号状态与账号/姓名关键字分页查询用户。
     */
    default Page<? extends UserAccountData> listUsers(Pageable pageable, Long orgId,
                                                      String accountStatus, String keyword) {
        return listUsers(pageable, orgId, accountStatus);
    }

    /**
     * 获取用户。
     */
    UserAccountData getUser(Long userId);

    /**
     * 修改状态。
     */
    UserAccountData changeStatus(Long userId, String targetStatus, String reason);

    /**
     * 修改状态。
     */
    UserAccountData changeStatus(Long userId, String targetStatus, String reason, Long operatorId);

    /**
     * 转移用户。
     */
    UserAccountData transferUser(Long userId, Long orgId, String post, Long operatorId);

    /**
     * 转换为视图。
     */
    UserView toView(UserAccountData user);

    /**
     * 获取目标数据并返回给调用方。
     */
    SensitiveUserView getSensitiveView(Long userId);
}
