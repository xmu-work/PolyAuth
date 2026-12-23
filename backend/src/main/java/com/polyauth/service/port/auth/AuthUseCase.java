/* 文件说明：AuthUseCase 负责认证相关职责。 */

package com.polyauth.service.port.auth;

/**
 * 认证与令牌用例契约。
 */
public interface AuthUseCase {

    /** 管理后台自身系统编码。 */
    String ADMIN_SYSTEM_CODE = "ADMIN";

    /**
     * 提交登录凭证并建立访问会话。
     */
    LoginResponse login(LoginRequest request);

    /**
     * 通知后端注销当前会话并清理本地登录状态。
     */
    void logout(String accessToken);

    /**
     * 校验令牌。
     */
    boolean validateToken(String token);

    /**
     * 获取目标数据并返回给调用方。
     */
    String getUserNo(Long userId);

    /**
     * 认证并返回处理结果。
     */
    Long authenticate(String token);

    /**
     * 认证会话。
     */
    AuthenticatedSession authenticateSession(String token);

    /**
     * 撤销用户令牌。
     */
    void revokeUserTokens(Long userId);

    /**
     * 修改密码。
     */
    void changePassword(Long userId, String oldPassword, String newPassword);
}
