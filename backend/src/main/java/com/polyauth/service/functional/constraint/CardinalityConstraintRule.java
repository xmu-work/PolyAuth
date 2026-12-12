package com.polyauth.service.functional.constraint;

import java.util.Optional;

/**
 * 基数约束：关系目标数量必须落在 [minCount, maxCount] 区间内。
 */
public final class CardinalityConstraintRule implements ConstraintRule {

    @Override
    public ConstraintType type() {
        return ConstraintType.CARDINALITY;
    }

    @Override
    public Optional<ConstraintViolation> evaluate(ConstraintContext context, ConstraintFact fact) {
        int count = context.resultingItemIds().size();
        if (fact.maxCount() != null && count > fact.maxCount()) {
            return Optional.of(new ConstraintViolation(
                    fact.constraintId(), type(),
                    "关系基数超限：最多允许 " + fact.maxCount() + " 项，当前 " + count + " 项"));
        }
        if (fact.minCount() != null && count < fact.minCount()) {
            return Optional.of(new ConstraintViolation(
                    fact.constraintId(), type(),
                    "关系基数不足：至少需要 " + fact.minCount() + " 项，当前 " + count + " 项"));
        }
        return Optional.empty();
    }
}
