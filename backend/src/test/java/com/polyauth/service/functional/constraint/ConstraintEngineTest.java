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

    @Test
    @DisplayName("开闭原则：新增规则 Bean 无需修改引擎")
    void newRuleCanBeRegisteredWithoutChangingEngine() {
        ConstraintRule forbidden = new ConstraintRule() {
            @Override
            public ConstraintType type() {
                return ConstraintType.MUTEX;
            }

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

    private ConstraintFact fact(Long id, ConstraintType type, Long subjectId,
                                List<Long> itemIds, Integer min, Integer max) {
        return new ConstraintFact(id, type, RelationScope.USER_ROLE, subjectId,
                itemIds, min, max, true, null);
    }

    private ConstraintContext context(Set<Long> resulting) {
        return new ConstraintContext(RelationScope.USER_ROLE, 7L, resulting, Set.of());
    }
}
