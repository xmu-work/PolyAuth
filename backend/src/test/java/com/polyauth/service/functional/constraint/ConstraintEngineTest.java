/* 文件说明：自动化测试：验证ConstraintEngine相关行为与边界约束。 */

package com.polyauth.service.functional.constraint;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 函数式约束引擎单元测试：覆盖基数、互斥、共现与开闭扩展。
 */
class ConstraintEngineTest {

    private final ConstraintEngine engine = new ConstraintEngine(List.of(
            new CardinalityConstraintRule(),
            new MutualExclusionConstraintRule(),
            new CoexistenceConstraintRule()));

    /**
     * 验证“基数约束：超过上限与低于下限均被拒绝”场景。
     */
    @Test
    @DisplayName("基数约束：超过上限与低于下限均被拒绝")
    void cardinalityRejectsOutOfRange() {
        ConstraintFact maxFact = fact(1L, ConstraintType.CARDINALITY,
                null, List.of(), null, 2);
        ConstraintFact minFact = fact(2L, ConstraintType.CARDINALITY,
                null, List.of(), 2, null);

        List<ConstraintViolation> tooMany = engine.evaluate(
                context(Set.of(1L, 2L, 3L)), List.of(maxFact));
        List<ConstraintViolation> tooFew = engine.evaluate(
                context(Set.of(1L)), List.of(minFact));

        assertThat(tooMany).hasSize(1);
        assertThat(tooMany.get(0).type()).isEqualTo(ConstraintType.CARDINALITY);
        assertThat(tooFew).hasSize(1);
    }

    /**
     * 验证“互斥约束：同时持有互斥集合中的两个目标被拒绝”场景。
     */
    @Test
    @DisplayName("互斥约束：同时持有互斥集合中的两个目标被拒绝")
    void mutualExclusionRejectsCoheldItems() {
        ConstraintFact mutex = fact(3L, ConstraintType.MUTEX,
                null, List.of(10L, 20L), null, null);

        assertThat(engine.evaluate(context(Set.of(10L, 20L)), List.of(mutex)))
                .hasSize(1);
        assertThat(engine.evaluate(context(Set.of(10L, 30L)), List.of(mutex)))
                .isEmpty();
    }

    /**
     * 验证“共现约束：出现任一目标时必须同时持有全部目标”场景。
     */
    @Test
    @DisplayName("共现约束：出现任一目标时必须同时持有全部目标")
    void coexistenceRequiresAllItems() {
        ConstraintFact coexist = fact(4L, ConstraintType.COEXISTENCE,
                null, List.of(10L, 20L), null, null);

        assertThat(engine.evaluate(context(Set.of(10L)), List.of(coexist)))
                .hasSize(1);
        assertThat(engine.evaluate(context(Set.of(10L, 20L)), List.of(coexist)))
                .isEmpty();
    }

    /**
     * 验证“开闭原则：新增规则 Bean 无需修改引擎”场景。
     */
    @Test
    @DisplayName("开闭原则：新增规则 Bean 无需修改引擎")
    void newRuleCanBeRegisteredWithoutChangingEngine() {
        ConstraintRule forbidden = new ConstraintRule() {
            /**
             * 返回匿名约束规则声明的约束类型。
             */
            @Override
            public ConstraintType type() {
                return ConstraintType.MUTEX;
            }

            /**
             * 判断匿名约束规则是否应禁止当前事实中的目标。
             */
            @Override
            public Optional<ConstraintViolation> evaluate(ConstraintContext context,
                                                          ConstraintFact fact) {
                return context.resultingItemIds().contains(99L)
                        ? Optional.of(new ConstraintViolation(fact.constraintId(),
                                type(), "禁止目标 99"))
                        : Optional.empty();
            }
        };
        ConstraintEngine extended = new ConstraintEngine(
                List.of(new MutualExclusionConstraintRule(), forbidden));
        ConstraintFact mutex = fact(5L, ConstraintType.MUTEX,
                null, List.of(1L, 2L), null, null);

        assertThat(extended.evaluate(context(Set.of(99L)), List.of(mutex)))
                .extracting(ConstraintViolation::message)
                .containsExactly("禁止目标 99");
    }

    /**
     * 验证“主体范围：指定主体的约束不影响其他主体”场景。
     */
    @Test
    @DisplayName("主体范围：指定主体的约束不影响其他主体")
    void subjectScopedFactsOnlyApplyToThatSubject() {
        ConstraintFact scoped = fact(6L, ConstraintType.CARDINALITY,
                7L, List.of(), null, 1);

        ConstraintContext sameSubject = new ConstraintContext(
                RelationScope.USER_ROLE, 7L, Set.of(1L, 2L), Set.of());
        ConstraintContext otherSubject = new ConstraintContext(
                RelationScope.USER_ROLE, 8L, Set.of(1L, 2L), Set.of());

        assertThat(engine.evaluate(sameSubject, List.of(scoped))).hasSize(1);
        assertThat(engine.evaluate(otherSubject, List.of(scoped))).isEmpty();
    }

    /**
     * 验证基数约束边界：恰好等于上限或下限时均视为满足。
     */
    @Test
    @DisplayName("基数边界：数量恰好等于上下限时放行")
    void cardinalityAcceptsExactBoundaryCounts() {
        ConstraintFact maxFact = fact(11L, ConstraintType.CARDINALITY,
                null, List.of(), null, 2);
        ConstraintFact minFact = fact(12L, ConstraintType.CARDINALITY,
                null, List.of(), 2, null);

        assertThat(engine.evaluate(context(Set.of(1L, 2L)), List.of(maxFact))).isEmpty();
        assertThat(engine.evaluate(context(Set.of(1L, 2L)), List.of(minFact))).isEmpty();
        assertThat(engine.evaluate(context(Set.of(1L)), List.of(maxFact))).isEmpty();
    }

    /**
     * 验证互斥约束边界：只持有 0 个或 1 个成员时不构成互斥冲突。
     */
    @Test
    @DisplayName("互斥边界：仅持有单个成员时放行")
    void mutualExclusionAllowsSingleOrZeroMember() {
        ConstraintFact mutex = fact(13L, ConstraintType.MUTEX,
                null, List.of(10L, 20L), null, null);

        assertThat(engine.evaluate(context(Set.of()), List.of(mutex))).isEmpty();
        assertThat(engine.evaluate(context(Set.of(10L)), List.of(mutex))).isEmpty();
    }

    /**
     * 验证约束按关系域隔离：角色-权限上的共现约束作用于权限集合。
     */
    @Test
    @DisplayName("关系域隔离：角色-权限共现约束与用户-角色约束互不串用")
    void constraintsApplyToTheirOwnRelationScope() {
        ConstraintFact rolePermissionCoexist = new ConstraintFact(
                14L, ConstraintType.COEXISTENCE, RelationScope.ROLE_PERMISSION,
                null, List.of(100L, 101L), null, null, true, null);
        ConstraintContext rolePermission = new ConstraintContext(
                RelationScope.ROLE_PERMISSION, 7L, Set.of(100L), Set.of());
        ConstraintContext userRole = new ConstraintContext(
                RelationScope.USER_ROLE, 7L, Set.of(100L), Set.of());

        assertThat(engine.evaluate(rolePermission, List.of(rolePermissionCoexist))).hasSize(1);
        assertThat(engine.evaluate(userRole, List.of(rolePermissionCoexist))).isEmpty();

        ConstraintContext complete = new ConstraintContext(
                RelationScope.ROLE_PERMISSION, 7L, Set.of(100L, 101L), Set.of());
        assertThat(engine.evaluate(complete, List.of(rolePermissionCoexist))).isEmpty();
    }

    /**
     * 验证停用的约束事实不参与求值。
     */
    @Test
    @DisplayName("停用约束不生效")
    void disabledFactsAreIgnored() {
        ConstraintFact disabled = new ConstraintFact(
                15L, ConstraintType.CARDINALITY, RelationScope.USER_ROLE,
                null, List.of(), null, 1, false, null);

        assertThat(engine.evaluate(context(Set.of(1L, 2L)), List.of(disabled))).isEmpty();
    }

    /**
     * 验证“停用约束不生效”场景。
     */
    private ConstraintFact fact(Long id, ConstraintType type, Long subjectId,
                                List<Long> itemIds, Integer min, Integer max) {
        return new ConstraintFact(id, type, RelationScope.USER_ROLE, subjectId,
                itemIds, min, max, true, null);
    }

    /**
     * 封装与上下文相关的辅助处理能力。
     */
    private ConstraintContext context(Set<Long> resulting) {
        return new ConstraintContext(RelationScope.USER_ROLE, 7L, resulting, Set.of());
    }
}
