/* 文件说明：ConstraintChecker 负责ConstraintChecker相关职责。 */

package com.polyauth.service.functional.constraint;

import com.polyauth.infrastructure.persistence.constraint.RelationConstraintStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * 约束检查的应用层薄壳：加载事实后交给纯函数引擎求值。
 *
 * <p>本类位于函数式目录，但不包含判定逻辑；判定全部在 {@link ConstraintEngine}
 * 与各 {@link ConstraintRule} 中完成。
 */
@Component
@RequiredArgsConstructor
public class ConstraintChecker {

    private final ConstraintEngine engine;
    private final RelationConstraintStore store;

    /**
     * 检查变更后关系集合是否满足全部约束。
     */
    public List<ConstraintViolation> check(RelationScope scope, Long subjectId,
                                           Set<Long> resultingItemIds) {
        ConstraintContext context = new ConstraintContext(
                scope, subjectId, resultingItemIds, Set.of());
        return engine.evaluate(context, store.loadFacts(scope));
    }

    /**
     * 读取指定关系域的约束事实，供回收级联等变更前分析使用。
     */
    public List<ConstraintFact> loadFacts(RelationScope scope) {
        return store.loadFacts(scope);
    }
}
