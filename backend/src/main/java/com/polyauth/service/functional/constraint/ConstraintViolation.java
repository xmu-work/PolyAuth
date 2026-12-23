/* 文件说明：ConstraintViolation 负责ConstraintViolation相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.Set;

/**
 * 一次约束求值产生的违规结果。
 *
 * <p>纯函数只返回违规描述与关联目标 ID，由各范式自己的异常体系翻译成业务错误码，
 * 并通过 {@link ConstraintViolationFormatter} 将目标 ID 转换为可读名称。
 */
public record ConstraintViolation(
        Long constraintId,
        ConstraintType type,
        String message,
        Set<Long> relatedItemIds) {

    /**
     * 兼容只提供违规文案的调用方。
     */
    public ConstraintViolation(Long constraintId, ConstraintType type, String message) {
        this(constraintId, type, message, Set.of());
    }

    /**
     * 冻结关联目标集合，保证求值结果不可变。
     */
    public ConstraintViolation {
        relatedItemIds = relatedItemIds == null ? Set.of() : Set.copyOf(relatedItemIds);
    }
}
