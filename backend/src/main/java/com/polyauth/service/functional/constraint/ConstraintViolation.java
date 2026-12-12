package com.polyauth.service.functional.constraint;

/**
 * 一次约束求值产生的违规结果。
 *
 * <p>纯函数只返回违规描述，由各范式自己的异常体系翻译成业务错误码。
 */
public record ConstraintViolation(
        Long constraintId,
        ConstraintType type,
        String message) {
}
