/* 文件说明：DddPersistenceConfiguration 负责应用运行所需的相关配置与组件装配。 */

package com.polyauth.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * DDD 策略的 JPA 持久化配置。
 *
 * <p>领域模型与结构化实体均不直接复用；启动为 ddd 时只装载 DDD 的
 * Entity 与 Repository，保证运行时只有一套活动映射。
 */
@Configuration
@ConditionalOnProperty(name = "app.backend-strategy", havingValue = "ddd")
@EntityScan(basePackages = {
        "com.polyauth.infrastructure.persistence.ddd.entity",
        "com.polyauth.infrastructure.persistence.constraint.entity"
})
@EnableJpaRepositories(basePackages = {
        "com.polyauth.infrastructure.persistence.ddd.repository",
        "com.polyauth.infrastructure.persistence.constraint.repository"
})
public class DddPersistenceConfiguration {
}
