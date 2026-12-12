package com.polyauth.service.ddd.reactive.functional;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

/**
 * 函数式路由声明（WebFlux RouterFunction）。
 *
 * <p>路由与处理器分离，新增高频查询只需追加一条路由，不修改已有处理器。
 */
@Configuration
@ConditionalOnProperty(name = "app.reactive.enabled", havingValue = "true")
public class ReactivePermissionRoutes {

    /**
     * 高频权限查询路由。
     */
    @Bean
    public RouterFunction<ServerResponse> highFrequencyPermissionRoutes(
            ReactivePermissionHandler handler) {
        return RouterFunctions.route()
                .GET("/reactive/permissions", handler::permissions)
                .GET("/reactive/permissions/check", handler::check)
                .GET("/reactive/users/{userId}/roles", handler::roleCodes)
                .build();
    }
}
