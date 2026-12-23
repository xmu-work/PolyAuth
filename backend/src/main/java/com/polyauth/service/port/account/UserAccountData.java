/* 文件说明：UserAccountData 负责用户账号相关职责。 */

package com.polyauth.service.port.account;

import java.time.LocalDateTime;

/**
 * 用户账号用例的共享返回模型。
 *
 * <p>端口只暴露业务字段，不暴露 JPA Entity；两套实现可以各自返回真实实体或快照，
 * 只要满足该只读契约即可。
 */
public interface UserAccountData {

    /**
     * 获取标识。
     */
    Long getId();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getUserNo();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getNameEnc();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getPhoneEnc();

    /**
     * 获取组织标识。
     */
    Long getOrgId();

    /**
     * 获取目标数据并返回给调用方。
     */
    String getPost();

    /**
     * 获取账号状态。
     */
    String getAccountStatus();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getLeaveTime();

    /**
     * 获取目标数据并返回给调用方。
     */
    LocalDateTime getLastLoginAt();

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
