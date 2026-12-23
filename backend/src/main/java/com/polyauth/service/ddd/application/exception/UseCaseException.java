/* 文件说明：UseCaseException 负责UseCaseException相关职责。 */

package com.polyauth.service.ddd.application.exception;

/**
 * 应用用例失败异常，携带稳定业务错误码。
 */
public class UseCaseException extends RuntimeException {

    private final ApplicationErrorCode errorCode;

    /**
     * 创建 UseCaseException 实例并完成对象初始化。
     */
    public UseCaseException(ApplicationErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * 封装与错误编码相关的辅助处理能力。
     */
    public ApplicationErrorCode errorCode() {
        return errorCode;
    }
}
