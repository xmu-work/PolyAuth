/* 文件说明：CacheConfiguration 负责应用运行所需的相关配置与组件装配。 */

package com.polyauth.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Cache 配置。
 *
 * <p>缓存后端由 {@code spring.cache.type} 决定：生产使用 Redis，
 * 本地无 Redis 时使用 simple 内存缓存。缓存故障只记录告警，不影响数据库读路径。
 */
@Configuration
@EnableCaching
public class CacheConfiguration implements CachingConfigurer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CacheConfiguration.class);

    /**
     * 缓存读写异常降级处理：Redis 不可用时穿透到数据库。
     */
    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            /**
             * 处理缓存读取异常并记录降级日志。
             */
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                LOGGER.warn("缓存读取失败，回退数据库 cache={} key={}: {}",
                        cache.getName(), key, exception.getMessage());
            }

            /**
             * 处理缓存写入异常并记录告警，保持数据库写路径继续执行。
             */
            @Override
            public void handleCachePutError(RuntimeException exception, Cache cache,
                                            Object key, Object value) {
                LOGGER.warn("缓存写入失败 cache={} key={}: {}",
                        cache.getName(), key, exception.getMessage());
            }

            /**
             * 处理缓存失效异常并记录告警，避免清理失败中断业务。
             */
            @Override
            public void handleCacheEvictError(RuntimeException exception, Cache cache,
                                              Object key) {
                LOGGER.warn("缓存失效失败 cache={} key={}: {}",
                        cache.getName(), key, exception.getMessage());
            }

            /**
             * 处理缓存清空异常并记录告警，避免清空失败中断业务。
             */
            @Override
            public void handleCacheClearError(RuntimeException exception, Cache cache) {
                LOGGER.warn("缓存清空失败 cache={}: {}",
                        cache.getName(), exception.getMessage());
            }
        };
    }
}
