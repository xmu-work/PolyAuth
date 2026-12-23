/* 文件说明：FullpowerSecurityConfiguration 负责 Fullpower 反应式后端的安全配置与组件装配。 */

package com.polyauth.service.fullpower.config;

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
@ConditionalOnProperty(name = "app.fullpower.enabled", havingValue = "true")
public class FullpowerSecurityConfiguration {

    /**
     * 封装 reactiveSecurityFilterChain 对应的辅助计算、转换或状态操作。
     */
    @Bean
    public SecurityWebFilterChain reactiveSecurityFilterChain(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange.anyExchange().permitAll())
                .build();
    }
}
