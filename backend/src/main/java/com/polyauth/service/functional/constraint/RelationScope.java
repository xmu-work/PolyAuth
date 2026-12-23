/* 文件说明：RelationScope 负责RelationScope相关职责。 */

package com.polyauth.service.functional.constraint;

/**
 * 约束作用的 RBAC 关系域。
 */
public enum RelationScope {

    /** 用户与角色关系：主体为用户，目标为角色。 */
    USER_ROLE,

    /** 角色与权限关系：主体为角色，目标为权限。 */
    ROLE_PERMISSION
}
