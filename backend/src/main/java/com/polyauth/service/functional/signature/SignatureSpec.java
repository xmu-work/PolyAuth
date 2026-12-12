package com.polyauth.service.functional.signature;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 关系数据的规范化签名文本。
 *
 * <p>纯函数：不做 HMAC 计算，只负责把业务字段稳定地序列化为唯一规范串。
 * 结构化后端与 DDD 后端共用同一套规范，保证签名可互验。
 */
public final class SignatureSpec {

    private static final String SEPARATOR = "\u001F";

    private SignatureSpec() {
    }

    /**
     * 用户信息的签名规范。
     */
    public static String user(Long id, String userNo, String nameEnc, String phoneEnc,
                              Long orgId, String post, String accountStatus, int deleted) {
        return canonical(
                "USER",
                id,
                userNo,
                nameEnc,
                phoneEnc,
                orgId,
                post,
                accountStatus,
                deleted);
    }

    /**
     * 用户-角色关系的签名规范。
     */
    public static String userRole(Long userId, Long roleId, String status,
                                  LocalDateTime effectiveTime, LocalDateTime expireTime) {
        return canonical(
                "USER_ROLE",
                userId,
                roleId,
                status,
                effectiveTime,
                expireTime);
    }

    /**
     * 角色-权限关系的签名规范。
     */
    public static String rolePermission(Long roleId, Long permissionId, String allowedAction) {
        return canonical(
                "ROLE_PERMISSION",
                roleId,
                permissionId,
                allowedAction);
    }

    private static String canonical(Object... parts) {
        StringBuilder builder = new StringBuilder();
        for (Object part : parts) {
            builder.append(Objects.toString(part, ""))
                    .append(SEPARATOR);
        }
        return builder.toString();
    }
}
