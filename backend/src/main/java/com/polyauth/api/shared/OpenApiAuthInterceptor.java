/* 文件说明：OpenApiAuthInterceptor 负责OpenApiAuthInterceptor相关职责。 */

package com.polyauth.api.shared;

import com.polyauth.service.port.auth.AuthUseCase;
import com.polyauth.service.port.auth.AuthenticatedSession;
import com.polyauth.service.port.openapi.OpenApiUseCase;
import com.polyauth.api.openapi.OpenApiAuth;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 开放 API（/open/**）认证拦截器。
 *
 * <p>携带 {@code X-App-Id} 时按接入方签名认证（可访问任意 userId）；
 * 否则回退为普通用户令牌认证，仅允许访问本人（见 {@link OpenApiAuth#requireUserScope}）。
 */
@Component
@RequiredArgsConstructor
public class OpenApiAuthInterceptor implements HandlerInterceptor {

    public static final String HEADER_APP_ID = "X-App-Id";
    public static final String HEADER_TIMESTAMP = "X-Timestamp";
    public static final String HEADER_NONCE = "X-Nonce";
    public static final String HEADER_SIGNATURE = "X-Signature";

    private final OpenApiUseCase openApiAuthenticator;
    private final AuthUseCase authService;

    /**
     * 封装 preHandle 对应的辅助计算、转换或状态操作。
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String appId = request.getHeader(HEADER_APP_ID);
        if (appId == null || appId.isBlank()) {
            AuthenticatedSession session =
                    authService.authenticateSession(bearerToken(request.getHeader("Authorization")));
            request.setAttribute(AuthInterceptor.ATTR_USER_ID, session.userId());
            request.setAttribute(AuthInterceptor.ATTR_SYSTEM_CODE, session.systemCode());
            request.setAttribute(OpenApiAuth.ATTR_MODE, OpenApiAuth.MODE_SELF);
            return true;
        }

        openApiAuthenticator.verify(appId,
                request.getHeader(HEADER_TIMESTAMP),
                request.getHeader(HEADER_NONCE),
                request.getHeader(HEADER_SIGNATURE));
        request.setAttribute(OpenApiAuth.ATTR_MODE, OpenApiAuth.MODE_SYSTEM);
        request.setAttribute(OpenApiAuth.ATTR_APP_ID, appId);
        return true;
    }

    /**
     * 封装 bearerToken 对应的辅助计算、转换或状态操作。
     */
    private String bearerToken(String authorization) {
        return AuthInterceptor.bearerToken(authorization);
    }
}
