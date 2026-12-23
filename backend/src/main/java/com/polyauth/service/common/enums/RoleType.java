/* 文件说明：RoleType 负责角色类型相关职责。 */

package com.polyauth.service.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 角色类型枚举。
 *
 * <p>对应数据库 iam_role.role_type 字段。
 * 当前项目仅支持功能角色。
 */
@Getter
public enum RoleType {

    FUNC("FUNC", "功能角色");

    private final String code;
    private final String description;

    RoleType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 封装 fromCode 对应的辅助计算、转换或状态操作。
     */
    public static RoleType fromCode(String code) {
        return Arrays.stream(values())
                .filter(e -> e.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("未知角色类型: " + code));
    }
}
