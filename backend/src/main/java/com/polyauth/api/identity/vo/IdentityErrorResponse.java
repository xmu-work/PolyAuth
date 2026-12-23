/* 文件说明：IdentityErrorResponse 负责身份错误响应相关职责。 */

package com.polyauth.api.identity.vo;

/**
 * 统一身份外部契约错误响应。
 *
 * @param code    字符串业务错误码
 * @param message 可直接展示的中文错误信息
 */
public record IdentityErrorResponse(String code, String message) {
}
