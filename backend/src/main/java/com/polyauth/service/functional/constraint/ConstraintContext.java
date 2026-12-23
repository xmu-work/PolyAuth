/* 文件说明：ConstraintContext 负责约束上下文相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 约束求值上下文。
 *
 * <p>约束只关心“变更后主体最终持有哪些目标”，因此上下文把当前集合与本次新增集合
 * 合并成 {@link #resultingItemIds()}，不暴露写入顺序。
 */
public record ConstraintContext(
        RelationScope scope,
        Long subjectId,
        Set<Long> currentItemIds,
        Set<Long> proposedItemIds) {

    /**
     * 冻结两个输入集合，保证求值过程纯粹、可重复。
     */
    public ConstraintContext {
        currentItemIds = currentItemIds == null ? Set.of() : Set.copyOf(currentItemIds);
        proposedItemIds = proposedItemIds == null ? Set.of() : Set.copyOf(proposedItemIds);
    }

    /**
     * 变更后的关系目标集合。
     */
    public Set<Long> resultingItemIds() {
        Set<Long> result = new LinkedHashSet<>(currentItemIds);
        result.addAll(proposedItemIds);
        return Set.copyOf(result);
    }
}
