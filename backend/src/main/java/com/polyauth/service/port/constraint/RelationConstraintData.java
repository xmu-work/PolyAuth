/* 文件说明：RelationConstraintData 负责RelationConstraint相关职责。 */

package com.polyauth.service.port.constraint;

import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;

import java.util.List;

/**
 * 关系约束对外数据契约。
 */
public record RelationConstraintData(
        Long constraintId,
        ConstraintType constraintType,
        RelationScope relationScope,
        Long subjectId,
        List<Long> itemIds,
        Integer minCount,
        Integer maxCount,
        boolean enabled,
        String description) {

    /**
     * 由函数式约束事实转换为对外契约。
     */
    public static RelationConstraintData from(ConstraintFact fact) {
        return new RelationConstraintData(fact.constraintId(), fact.type(), fact.scope(),
                fact.subjectId(), fact.itemIds(), fact.minCount(), fact.maxCount(),
                fact.enabled(), fact.description());
    }
}
