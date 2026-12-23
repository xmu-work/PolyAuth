/* 文件说明：MutualExclusionConstraintRule 负责MutualExclusionConstraintRule相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 互斥约束：同一主体不能同时持有集合中的两个及以上目标。
 *
 * <p>支持二元互斥与多元互斥；历史 {@code iam_role_exclusion} 会被适配成二元事实后复用本规则。
 */
public final class MutualExclusionConstraintRule implements ConstraintRule {

    /**
     * 封装与类型相关的辅助处理能力。
     */
    @Override
    public ConstraintType type() {
        return ConstraintType.MUTEX;
    }

    /**
     * 封装 evaluate 对应的辅助计算、转换或状态操作。
     */
    @Override
    public Optional<ConstraintViolation> evaluate(ConstraintContext context, ConstraintFact fact) {
        Set<Long> held = context.resultingItemIds().stream()
                .filter(fact.itemIds()::contains)
                .collect(Collectors.toUnmodifiableSet());
        if (held.size() <= 1) {
            return Optional.empty();
        }
        return Optional.of(new ConstraintViolation(
                fact.constraintId(), type(),
                "目标互斥：不能同时持有 " + held.stream().sorted().toList(), held));
    }
}
