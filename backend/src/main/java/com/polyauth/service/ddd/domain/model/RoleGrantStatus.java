/* 文件说明：定义角色授权状态领域模型及其承载的业务规则。 */

package com.polyauth.service.ddd.domain.model;

/**
 * 用户角色授权状态。
 */
public enum RoleGrantStatus {
    ACTIVE,
    EXPIRED,
    REVOKED
}
