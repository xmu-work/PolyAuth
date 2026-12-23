/* 文件说明：CoexistenceConstraintRule 负责CoexistenceConstraintRule相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 共现约束：集合中任一目标出现时，集合内全部目标必须同时出现。
 *
 * <p>例如“用户有角色 A 就必须同时有角色 B”“角色有权限 A 就必须同时有权限 B”。
 */
public final class CoexistenceConstraintRule implements ConstraintRule {

    /**
     * 封装与类型相关的辅助处理能力。
     */
    @Override
    public ConstraintType type() {
        return ConstraintType.COEXISTENCE;
    }

    /**
     * 封装 evaluate 对应的辅助计算、转换或状态操作。
     */
    @Override
    public Optional<ConstraintViolation> evaluate(ConstraintContext context, ConstraintFact fact) {
        Set<Long> items = fact.itemIds().stream()
                .collect(Collectors.toUnmodifiableSet());
        if (items.size() < 2) {
            return Optional.empty();
        }
        Set<Long> result = context.resultingItemIds();
        boolean anyPresent = items.stream().anyMatch(result::contains);
        if (!anyPresent) {
            return Optional.empty();
        }
        Set<Long> missing = items.stream()
                .filter(item -> !result.contains(item))
                .collect(Collectors.toUnmodifiableSet());
        if (missing.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ConstraintViolation(
                fact.constraintId(), type(),
                "目标共现：缺少必须同时持有的 " + missing.stream().sorted().toList(), missing));
    }
}
