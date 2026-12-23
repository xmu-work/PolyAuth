/* 文件说明：ApplicationErrorCode 负责ApplicationErrorCode相关职责。 */

package com.polyauth.service.ddd.application.exception;

/**
 * 应用层稳定错误码，与两套后端外部契约保持一致。
 */
public enum ApplicationErrorCode {
    PARAM_INVALID(1001, 400),
    IDEMPOTENCY_CONFLICT(1004, 409),
    RESOURCE_NOT_FOUND(1005, 404),
    METHOD_NOT_ALLOWED(1006, 405),
    UNAUTHENTICATED(2001, 401),
    TOKEN_INVALID(2002, 401),
    TOKEN_EXPIRED(2003, 401),
    TOKEN_REVOKED(2004, 401),
    ACCOUNT_SEALED(2005, 403),
    ACCOUNT_DISABLED(2006, 403),
    NO_FUNCTION_PERM(2007, 403),
    SIGNATURE_INVALID(2009, 401),
    REPLAY_DETECTED(2010, 401),
    APP_DISABLED(2011, 403),
    ROLE_INHERIT_CYCLE(3002, 409),
    ORGANIZATION_INVALID_MOVE(3003, 409),
    USER_ALREADY_SEALED(3004, 409),
    GRANT_DUPLICATE(3005, 409),
    LOCK_ACQUIRE_FAILED(3008, 409),
    ROLE_EXCLUSION_CONFLICT(3011, 409),
    RELATION_CONSTRAINT_VIOLATION(3012, 409),
    DATA_TAMPERED(3013, 409),
    TARGET_USER_ABNORMAL(3010, 409),
    RESOURCE_DUPLICATE(3009, 409),
    INTERNAL_ERROR(5000, 500),
    SERVICE_UNAVAILABLE(5001, 503);

    private final int code;
    private final int httpStatus;

    ApplicationErrorCode(int code, int httpStatus) {
        this.code = code;
        this.httpStatus = httpStatus;
    }

    /**
     * 封装与编码相关的辅助处理能力。
     */
    public int code() {
        return code;
    }

    /**
     * 封装 httpStatus 对应的辅助计算、转换或状态操作。
     */
    public int httpStatus() {
        return httpStatus;
    }
}
