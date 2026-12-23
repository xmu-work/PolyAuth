/* 文件说明：封装 LoginResult 用例向调用方返回的业务结果。 */

package com.polyauth.service.ddd.application.result;

/**
 * 登录成功结果。
 */
public record LoginResult(String accessToken, String tokenType, long expiresIn,
                          String userId, String displayName, String accountStatus) {
}
