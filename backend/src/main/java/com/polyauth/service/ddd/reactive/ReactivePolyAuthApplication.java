package com.polyauth.service.ddd.reactive;

import org.springframework.boot.SpringApplication;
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
 * 满血模型（DDD）专用的 WebFlux + R2DBC 只读应用。
 *
 * <p>独立进程运行，默认端口 8081，仅暴露高频权限查询 API；
 * 主 MVC 应用通过 {@code app.reactive.enabled=false} 忽略本包。
 */
@SpringBootApplication(
        scanBasePackages = "com.polyauth.service.ddd.reactive",
        exclude = {
                DataSourceAutoConfiguration.class,
                com.alibaba.druid.spring.boot3.autoconfigure.DruidDataSourceAutoConfigure.class,
                DataSourceHealthContributorAutoConfiguration.class,
                HibernateJpaAutoConfiguration.class,
                JpaRepositoriesAutoConfiguration.class,
                MongoAutoConfiguration.class,
                MongoDataAutoConfiguration.class,
                MongoRepositoriesAutoConfiguration.class,
                RedisAutoConfiguration.class,
                RedisRepositoriesAutoConfiguration.class
        })
@ConditionalOnProperty(name = "app.reactive.enabled", havingValue = "true")
public class ReactivePolyAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReactivePolyAuthApplication.class, args);
    }
}
