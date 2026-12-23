/* 文件说明：IdentityAccessPolicy 负责身份访问策略相关职责。 */

package com.polyauth.service.port.identity;

import java.util.Set;

/**
 * 统一身份外部接口共用的访问策略常量。
 *
 * <p>结构化与 DDD 两套实现共同引用这里的权限码、角色码和拒绝提示，
 * 避免同一业务规则在两处各写一份而逐渐漂移。
 */
public final class IdentityAccessPolicy {

    /** 按统一身份标识查询用户所需的教师权限码。 */
    public static final String TEACHER_PERMISSION_CODE = "TEC";

    /** 允许查询统一身份审计日志的前端权限码。 */
    public static final Set<String> AUDIT_QUERY_PERMISSIONS = Set.of("AV", "MLG");

    /** 允许查询统一身份审计日志的外部角色码。 */
    public static final Set<String> AUDIT_QUERY_ROLES = Set.of("admin", "teacher");

    /** 无教师权限时对调用方的提示。 */
    public static final String TEACHER_LOOKUP_DENIED = "你没有添加教师的权限。";

    /** 无审计日志查询权限时对调用方的提示。 */
    public static final String AUDIT_QUERY_DENIED = "你没有查看课程日志的权限。";

    /**
     * 创建 IdentityAccessPolicy 实例并完成对象初始化。
     */
    private IdentityAccessPolicy() {
    }
}
