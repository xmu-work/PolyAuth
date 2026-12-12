package com.polyauth.config;

import com.polyauth.service.functional.constraint.CardinalityConstraintRule;
import com.polyauth.service.functional.constraint.CoexistenceConstraintRule;
import com.polyauth.service.functional.constraint.ConstraintRule;
import com.polyauth.service.functional.constraint.MutualExclusionConstraintRule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RBAC2 约束规则注册。
 *
 * <p>新增约束类型时只需在此（或任意配置类）注册新的 {@link ConstraintRule} Bean，
 * {@code ConstraintEngine} 会自动收集，无需修改引擎。
 */
@Configuration
public class ConstraintConfiguration {

    @Bean
    public ConstraintRule cardinalityConstraintRule() {
        return new CardinalityConstraintRule();
    }

    @Bean
    public ConstraintRule mutualExclusionConstraintRule() {
        return new MutualExclusionConstraintRule();
    }

    @Bean
    public ConstraintRule coexistenceConstraintRule() {
        return new CoexistenceConstraintRule();
    }
}
