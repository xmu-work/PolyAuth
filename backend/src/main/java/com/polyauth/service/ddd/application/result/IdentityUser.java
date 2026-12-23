/* 文件说明：封装 IdentityUser 用例向调用方返回的业务结果。 */

package com.polyauth.service.ddd.application.result;

/**
 * 统一身份用户摘要。
 */
public record IdentityUser(String userId, String no, String name) {
}
