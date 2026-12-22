package com.polyauth.infrastructure.persistence;

import com.polyauth.infrastructure.persistence.constraint.JpaRelationConstraintStore;
import com.polyauth.service.functional.constraint.ConstraintFact;
import com.polyauth.service.functional.constraint.ConstraintType;
import com.polyauth.service.functional.constraint.RelationScope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证基于 Spring Data JPA 的关系约束存储读写与清理。
 */
@SpringBootTest(properties = {
        "app.backend-strategy=structured",
        "spring.datasource.type=com.zaxxer.hikari.HikariDataSource",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.url=jdbc:h2:mem:constraint_store;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.signature.backfill=false"
})
class JpaRelationConstraintStoreTest {

    @Autowired
    private JpaRelationConstraintStore store;

    @Test
    @DisplayName("JPA 约束存储支持新建、按域加载与删除")
    void createLoadAndDeleteConstraint() {
        ConstraintFact mutex = new ConstraintFact(
                null, ConstraintType.MUTEX, RelationScope.USER_ROLE,
                null, List.of(101L, 102L), null, null, true, "互斥测试");
        ConstraintFact saved = store.create(mutex, 1L);

        assertThat(saved.constraintId()).isNotNull().isPositive();
        assertThat(store.findAll())
                .anySatisfy(fact -> {
                    assertThat(fact.constraintId()).isEqualTo(saved.constraintId());
                    assertThat(fact.itemIds()).containsExactly(101L, 102L);
                    assertThat(fact.description()).isEqualTo("互斥测试");
                });
        assertThat(store.loadFacts(RelationScope.USER_ROLE))
                .anySatisfy(fact -> assertThat(fact.constraintId())
                        .isEqualTo(saved.constraintId()));
        assertThat(store.loadFacts(RelationScope.ROLE_PERMISSION))
                .noneSatisfy(fact -> assertThat(fact.constraintId())
                        .isEqualTo(saved.constraintId()));

        store.delete(saved.constraintId());
        assertThat(store.findAll())
                .noneSatisfy(fact -> assertThat(fact.constraintId())
                        .isEqualTo(saved.constraintId()));
    }
}
