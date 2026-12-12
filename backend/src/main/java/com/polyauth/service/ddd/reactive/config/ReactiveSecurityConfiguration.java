package com.polyauth.service.ddd.reactive.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * 响应式只读 API 的安全配置。
 *
 * <p>本进程只提供内网高频查询；认证由上游网关或主应用令牌体系承担，
 * 因此这里显式放行全部请求并关闭 CSRF，避免 Spring Security 默认拦截。
 */
@Configuration
@EnableWebFluxSecurity
@ConditionalOnProperty(name = "app.reactive.enabled", havingValue = "true")
public class ReactiveSecurityConfiguration {

    @Bean
    public SecurityWebFilterChain reactiveSecurityFilterChain(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange.anyExchange().permitAll())
                .build();
    }
}
