/* 文件说明：SignatureSpec 负责SignatureSpec相关职责。 */

package com.polyauth.service.functional.signature;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * 关系数据的规范化签名文本。
 *
 * <p>纯函数：不做 HMAC 计算，只负责把业务字段稳定地序列化为唯一规范串。
 * 结构化后端与 DDD 后端共用同一套规范，保证签名可互验。
 */
public final class SignatureSpec {

    private static final String SEPARATOR = "\u001F";

    /**
     * 创建 SignatureSpec 实例并完成对象初始化。
     */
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
        // 数据库 DATETIME 只保存到秒，签名前统一截断纳秒，避免写入后再读取校验失败
        return canonical(
                "USER_ROLE",
                userId,
                roleId,
                status,
                truncateToSeconds(effectiveTime),
                truncateToSeconds(expireTime));
    }

    /**
     * 封装 truncateToSeconds 对应的辅助计算、转换或状态操作。
     */
    private static LocalDateTime truncateToSeconds(LocalDateTime value) {
        return value == null ? null : value.truncatedTo(ChronoUnit.SECONDS);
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

    /**
     * 按固定字段顺序拼接规范化字符串。
     */
    private static String canonical(Object... parts) {
        StringBuilder builder = new StringBuilder();
        for (Object part : parts) {
            builder.append(Objects.toString(part, ""))
                    .append(SEPARATOR);
        }
        return builder.toString();
    }
}
