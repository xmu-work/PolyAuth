/* 文件说明：FullpowerApplication 是 Fullpower 反应式后端启动入口，负责初始化对应的 Spring Boot 运行环境。 */

package com.polyauth.service.fullpower;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.actuate.autoconfigure.jdbc.DataSourceHealthContributorAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;

/**
 * 满血模型（Fullpower）独立设计的 WebFlux + R2DBC 只读应用。
 *
 * <p>与 {@code service.structured}、{@code service.ddd} 并列的独立设计实现，
 * 独立进程运行，默认端口 8081，仅暴露高频权限查询 API；
 * 主 MVC 应用通过 {@code app.fullpower.enabled=false} 忽略本包。
 */
@SpringBootApplication(
        scanBasePackages = "com.polyauth.service.fullpower",
        exclude = {
                DataSourceAutoConfiguration.class,
                DataSourceHealthContributorAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                JpaRepositoriesAutoConfiguration.class,
                MongoAutoConfiguration.class,
                MongoDataAutoConfiguration.class,
                MongoRepositoriesAutoConfiguration.class,
                RedisAutoConfiguration.class,
                RedisRepositoriesAutoConfiguration.class
        })
@ConditionalOnProperty(name = "app.fullpower.enabled", havingValue = "true")
public class FullpowerApplication {

    /**
     * 启动应用并完成框架初始化。
     */
    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(FullpowerApplication.class);
        // 显式声明响应式 Web 类型，避免与主 MVC 应用的类路径推断冲突
        application.setWebApplicationType(WebApplicationType.REACTIVE);
        application.run(args);
    }
}
