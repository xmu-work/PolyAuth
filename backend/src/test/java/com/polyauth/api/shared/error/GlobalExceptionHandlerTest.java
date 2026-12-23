/* 文件说明：自动化测试：验证GlobalExceptionHandler相关行为与边界约束。 */

package com.polyauth.api.shared.error;

import com.polyauth.api.identity.vo.IdentityErrorResponse;
import com.polyauth.api.shared.Result;
import com.polyauth.service.ddd.application.exception.ApplicationErrorCode;
import com.polyauth.service.ddd.application.exception.UseCaseException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 双实现共享的统一异常出口契约测试。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    /**
     * 验证“FR-33 不存在的 operationId 返回 API_OPERATION_NOT_FOUND”场景。
     */
    @Test
    @DisplayName("FR-33 不存在的 operationId 返回 API_OPERATION_NOT_FOUND")
    void missingOperationUsesStableIdentityCode() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/auth/api-permissions/missing");

        ResponseEntity<?> response = handler.handleUseCase(
                new UseCaseException(ApplicationErrorCode.RESOURCE_NOT_FOUND, "没有找到对应的 API 操作"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isInstanceOf(IdentityErrorResponse.class);
        IdentityErrorResponse body = (IdentityErrorResponse) response.getBody();
        assertThat(body.code()).isEqualTo("API_OPERATION_NOT_FOUND");
    }

    /**
     * 验证“FR-34 令牌校验失败使用管理端数字错误码”场景。
     */
    @Test
    @DisplayName("FR-34 令牌校验失败使用管理端数字错误码")
    void validateFailureUsesManagementEnvelope() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/users");

        ResponseEntity<?> response = handler.handleUseCase(
                new UseCaseException(ApplicationErrorCode.UNAUTHENTICATED, "请先登录"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).isInstanceOf(Result.class);
        Result<?> body = (Result<?>) response.getBody();
        assertThat(body.getCode()).isEqualTo(2001);
    }

    /**
     * 验证“管理端 HTTP 方法不匹配返回 405/1006”场景。
     */
    @Test
    @DisplayName("管理端 HTTP 方法不匹配返回 405/1006")
    void managementMethodNotAllowedUses1006() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/systems/1");

        ResponseEntity<?> response = handler.handleMethodNotAllowed(
                new HttpRequestMethodNotSupportedException("POST"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isInstanceOf(Result.class);
        Result<?> body = (Result<?>) response.getBody();
        assertThat(body.getCode()).isEqualTo(1006);
    }

    /**
     * 验证“统一身份 HTTP 方法不匹配返回 405/METHOD_NOT_ALLOWED”场景。
     */
    @Test
    @DisplayName("统一身份 HTTP 方法不匹配返回 405/METHOD_NOT_ALLOWED")
    void identityMethodNotAllowedUsesStringCode() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/auth/me");

        ResponseEntity<?> response = handler.handleMethodNotAllowed(
                new HttpRequestMethodNotSupportedException("POST"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getBody()).isInstanceOf(IdentityErrorResponse.class);
        IdentityErrorResponse body = (IdentityErrorResponse) response.getBody();
        assertThat(body.code()).isEqualTo("METHOD_NOT_ALLOWED");
    }

    /**
     * 验证“管理端 SERVICE_UNAVAILABLE 返回 503/5001”场景。
     */
    @Test
    @DisplayName("管理端 SERVICE_UNAVAILABLE 返回 503/5001")
    void managementServiceUnavailableUses5001() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/roles");

        ResponseEntity<?> response = handler.handleUseCase(
                new UseCaseException(ApplicationErrorCode.SERVICE_UNAVAILABLE, "服务暂不可用"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isInstanceOf(Result.class);
        Result<?> body = (Result<?>) response.getBody();
        assertThat(body.getCode()).isEqualTo(5001);
    }

    /**
     * 验证“统一身份 SERVICE_UNAVAILABLE 返回 503/IDENTITY_SERVICE_UNAVAILABLE”场景。
     */
    @Test
    @DisplayName("统一身份 SERVICE_UNAVAILABLE 返回 503/IDENTITY_SERVICE_UNAVAILABLE")
    void identityServiceUnavailableUsesStringCode() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/auth/me");

        ResponseEntity<?> response = handler.handleUseCase(
                new UseCaseException(ApplicationErrorCode.SERVICE_UNAVAILABLE, "暂不可用"),
                request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isInstanceOf(IdentityErrorResponse.class);
        IdentityErrorResponse body = (IdentityErrorResponse) response.getBody();
        assertThat(body.code()).isEqualTo("IDENTITY_SERVICE_UNAVAILABLE");
        assertThat(body.message()).isEqualTo("统一身份认证暂时不可用，请稍后重试。");
    }
}
