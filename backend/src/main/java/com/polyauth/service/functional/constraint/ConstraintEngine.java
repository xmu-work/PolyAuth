/* 文件说明：ConstraintEngine 负责ConstraintEngine相关职责。 */

package com.polyauth.service.functional.constraint;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 纯函数式约束求值器。
 *
 * <p>只依赖 {@link ConstraintRule} 列表，不感知数据库、事务或异常体系。
 * 新增规则时 Spring 会自动收集新的 Bean，满足开闭原则。
 */
@Component
public class ConstraintEngine {

    private final List<ConstraintRule> rules;

    /**
     * 收集全部规则实现。
     */
    public ConstraintEngine(List<ConstraintRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /**
     * 对全部事实求值，返回所有违规项。
     */
    public List<ConstraintViolation> evaluate(ConstraintContext context,
                                              List<ConstraintFact> facts) {
        if (facts == null || facts.isEmpty()) {
            return List.of();
        }
        return facts.stream()
                .flatMap(fact -> evaluateFact(context, fact).stream())
                .toList();
    }

    /**
     * 只返回第一条违规，便于业务层快速失败。
     */
    public Optional<ConstraintViolation> firstViolation(ConstraintContext context,
                                                        List<ConstraintFact> facts) {
        if (facts == null || facts.isEmpty()) {
            return Optional.empty();
        }
        return facts.stream()
                .map(fact -> evaluateFact(context, fact))
                .flatMap(Optional::stream)
                .findFirst();
    }

    /**
     * 封装 evaluateFact 对应的辅助计算、转换或状态操作。
     */
    private Optional<ConstraintViolation> evaluateFact(ConstraintContext context,
                                                       ConstraintFact fact) {
        return rules.stream()
                .filter(rule -> rule.supports(context, fact))
                .map(rule -> rule.evaluate(context, fact))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
