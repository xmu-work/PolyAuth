/* 文件说明：定义账号状态领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

/**
 * 用户账号状态。
 */
public enum AccountStatus {
    NORMAL,
    DISABLED,
    SEALED,
    LOCKED
}
