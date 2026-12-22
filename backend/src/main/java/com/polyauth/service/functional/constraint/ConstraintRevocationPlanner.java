package com.polyauth.service.functional.constraint;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 回收关系目标时的共现级联计划器。
 *
 * <p>共现约束要求集合内目标同时持有或同时缺失：当用户请求回收集合内任一目标时，
 * 仍需保留在同组共现约束中的其他目标必须一并回收，避免出现“只剩其中一个”的违规状态。
 * 支持多组共现约束及链式共现的闭包计算。
 */
public final class ConstraintRevocationPlanner {

    private ConstraintRevocationPlanner() {
    }

    /**
     * 计算本次回收需要一并回收的目标集合。
     *
     * @param scope          关系域
     * @param subjectId      约束主体（用户或角色 ID）
     * @param activeItems    当前有效的关系目标集合
     * @param requestedItems 本次显式请求回收的目标集合
     * @param facts          当前关系域的全部约束事实
     * @return 需要一并回收的完整目标集合（包含 requestedItems 中实际有效的部分）
     */
    public static Set<Long> plan(RelationScope scope, Long subjectId,
                                 Set<Long> activeItems, Set<Long> requestedItems,
                                 List<ConstraintFact> facts) {
        Set<Long> remaining = new HashSet<>(activeItems);
        Set<Long> toRevoke = new HashSet<>();
        for (Long requested : requestedItems) {
            if (activeItems.contains(requested)) {
                remaining.remove(requested);
            }
            toRevoke.add(requested);
        }
        boolean changed;
        do {
            changed = false;
            for (ConstraintFact fact : facts) {
                if (fact.type() != ConstraintType.COEXISTENCE
                        || !fact.appliesTo(scope, subjectId)) {
                    continue;
                }
                Set<Long> items = new HashSet<>(fact.itemIds());
                if (items.size() < 2) {
                    continue;
                }
                boolean anyRemaining = items.stream().anyMatch(remaining::contains);
                if (!anyRemaining || remaining.containsAll(items)) {
                    continue;
                }
                // 该共现组已被本次回收破坏：把组内仍保留的目标全部纳入级联回收。
                for (Long item : items) {
                    if (remaining.remove(item)) {
                        toRevoke.add(item);
                        changed = true;
                    }
                }
            }
        } while (changed);
        return toRevoke;
    }
}
