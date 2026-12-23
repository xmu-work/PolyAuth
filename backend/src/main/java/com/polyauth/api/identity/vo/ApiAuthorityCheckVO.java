/* 文件说明：ApiAuthorityCheckVO 接口数据模型，用于在 HTTP 边界传递ApiAuthorityCheck相关字段。 */

package com.polyauth.api.identity.vo;

/**
 * API operationId 调用权限响应。
 *
 * @param operationId 目标接口 operationId
 * @param allowed     是否允许调用
 */
public record ApiAuthorityCheckVO(String operationId, boolean allowed) {
}
