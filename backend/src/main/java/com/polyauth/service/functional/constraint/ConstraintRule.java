/* 文件说明：ConstraintRule 负责ConstraintRule相关职责。 */

package com.polyauth.service.functional.constraint;

import java.util.Optional;

/**
 * 单类约束的求值规则。
 *
 * <p>开闭原则扩展点：新增约束类型时只需实现本接口并注册为 Spring Bean，
 * {@link ConstraintEngine} 不需要任何修改。
 */
public interface ConstraintRule {

    /**
     * 规则负责的约束类型。
     */
    ConstraintType type();

    /**
     * 对一条事实求值；无违规时返回空。
     */
    Optional<ConstraintViolation> evaluate(ConstraintContext context, ConstraintFact fact);

    /**
     * 判断事实是否应由本规则处理。
     */
    default boolean supports(ConstraintContext context, ConstraintFact fact) {
        return fact.type() == type()
                && fact.appliesTo(context.scope(), context.subjectId());
    }
}
