/* 文件说明：ClockConfiguration 属于基础设施实现，负责Clock相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * 为领域与应用用例提供统一可替换时钟。
 */
@Configuration
public class ClockConfiguration {

    /**
     * 生产环境使用系统时钟。
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
