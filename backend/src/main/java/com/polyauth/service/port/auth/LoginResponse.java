/* 文件说明：LoginResponse 负责登录响应相关职责。 */

package com.polyauth.service.port.auth;

import lombok.Data;

/**
 * 登录响应 DTO。
 */
@Data
public class LoginResponse {
    private String accessToken;
    private String tokenType;
    private long expiresIn;
    private String userId;
    private String displayName;
    private String accountStatus;
}
