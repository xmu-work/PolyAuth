/* 文件说明：ConstraintFact 负责ConstraintFact相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.List;

/**
 * 一条不可变的关系约束事实。
 *
 * <p>{@code itemIds} 对互斥约束表示互斥集合，对共现约束表示“任一出现则全部出现”的集合；
 * 对基数约束该字段为空，由 {@code minCount}/{@code maxCount} 表达上下限。
 *
 * <p>{@code subjectId} 为空表示该约束对全部主体生效；否则只作用于指定用户或角色。
 */
public record ConstraintFact(
        Long constraintId,
        ConstraintType type,
        RelationScope scope,
        Long subjectId,
        List<Long> itemIds,
        Integer minCount,
        Integer maxCount,
        boolean enabled,
        String description) {

    /**
     * 复制一份只读事实，避免调用方后续修改集合。
     */
    public ConstraintFact {
        itemIds = itemIds == null ? List.of() : List.copyOf(itemIds);
    }

    /**
     * 判断约束是否作用于给定主体。
     */
    public boolean appliesTo(RelationScope targetScope, Long targetSubjectId) {
        return enabled
                && scope == targetScope
                && (subjectId == null || subjectId.equals(targetSubjectId));
    }
}
