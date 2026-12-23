/* 文件说明：RedisReplayGuard 属于基础设施实现，负责RedisReplayGuard相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.cache;

import com.polyauth.service.structured.openapi.ReplayGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

/**
 * 基于 Spring Cache 抽象的开放 API nonce 防重放实现。
 *
 * <p>通过缓存 {@code putIfAbsent} 的原子语义占用 nonce，TTL 由 Spring Cache 配置决定。
 */
@Component
@RequiredArgsConstructor
public class RedisReplayGuard implements ReplayGuard {

    private static final String CACHE_NAME = "openApiNonce";

    private final CacheManager cacheManager;

    /**
     * 封装 tryUse 对应的辅助计算、转换或状态操作。
     */
    @Override
    public boolean tryUse(String appId, String nonce) {
        String key = appId + ":" + nonce;
        Cache cache = cacheManager.getCache(CACHE_NAME);
        if (cache == null) {
            throw new IllegalStateException("未配置防重放缓存: " + CACHE_NAME);
        }
        return cache.putIfAbsent(key, "1") == null;
    }
}
