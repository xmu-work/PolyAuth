/* 文件说明：StructuredPersistenceConfiguration 负责应用运行所需的相关配置与组件装配。 */

package com.polyauth.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * 结构化策略的 JPA 持久化配置。
 *
 * <p>按 {@code app.backend-strategy} 只装载一套 Entity 与 Repository，
 * 避免两套映射同时注册到同一个 Hibernate SessionFactory。
 */
@Configuration
@ConditionalOnProperty(
        name = "app.backend-strategy", havingValue = "structured", matchIfMissing = true)
@EntityScan(basePackages = {
        "com.polyauth.infrastructure.persistence.structured.entity",
        "com.polyauth.infrastructure.persistence.constraint.entity"
})
@EnableJpaRepositories(basePackages = {
        "com.polyauth.infrastructure.persistence.structured.repository",
        "com.polyauth.infrastructure.persistence.constraint.repository"
})
public class StructuredPersistenceConfiguration {
}
