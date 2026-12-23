/* 文件说明：PermissionCheckVO 接口数据模型，用于在 HTTP 边界传递PermissionCheck相关字段。 */

package com.polyauth.api.identity.vo;

/**
 * 单权限码校验响应。
 *
 * @param allowed 是否已授权
 */
public record PermissionCheckVO(boolean allowed) {
}
