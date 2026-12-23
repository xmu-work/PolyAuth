/* 文件说明：RedisIdempotencyStore 属于基础设施实现，负责RedisIdempotencyStore相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.cache;

import com.polyauth.service.structured.idempotency.IdempotencyStore;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

/**
 * 基于 Spring Cache 抽象的幂等键存储。
 *
 * <p>缓存后端由 {@code spring.cache.type} 决定（生产为 Redis），通过
 * {@code putIfAbsent} 的原子语义占用幂等键，并通过独立缓存保存首次响应。
 * 幂等键与响应的过期时间统一由 Spring Cache TTL 配置管理。
 */
@Component
@RequiredArgsConstructor
public class RedisIdempotencyStore implements IdempotencyStore {

    private static final String FP_CACHE_NAME = "idempotencyFingerprint";
    private static final String RESP_CACHE_NAME = "idempotencyResponse";

    private final CacheManager cacheManager;

    /**
     * 封装 acquire 对应的辅助计算、转换或状态操作。
     */
    @Override
    public Status acquire(String key, String fingerprint, long ttlSeconds) {
        Cache fingerprintCache = cache(FP_CACHE_NAME);
        Cache responseCache = cache(RESP_CACHE_NAME);
        Cache.ValueWrapper existing = fingerprintCache.putIfAbsent(key, fingerprint);
        if (existing == null) {
            responseCache.evict(key);
            return Status.ACQUIRED;
        }
        Object existingFingerprint = existing.get();
        if (!fingerprint.equals(existingFingerprint)) {
            return Status.CONFLICT;
        }
        return responseCache.get(key) != null ? Status.COMPLETED : Status.IN_PROGRESS;
    }

    /**
     * 获取响应。
     */
    @Override
    public String getResponse(String key) {
        Cache.ValueWrapper wrapper = cache(RESP_CACHE_NAME).get(key);
        return wrapper == null ? null : String.valueOf(wrapper.get());
    }

    /**
     * 封装 complete 对应的辅助计算、转换或状态操作。
     */
    @Override
    public void complete(String key, int status, String body, long ttlSeconds) {
        Cache fingerprintCache = cache(FP_CACHE_NAME);
        Cache responseCache = cache(RESP_CACHE_NAME);
        Cache.ValueWrapper fingerprint = fingerprintCache.get(key);
        if (fingerprint != null) {
            // 刷新占用记录，使其与首次响应保持同一过期窗口。
            fingerprintCache.put(key, fingerprint.get());
        }
        responseCache.put(key, status + "\n" + (body == null ? "" : body));
    }

    /**
     * 封装 release 对应的辅助计算、转换或状态操作。
     */
    @Override
    public void release(String key) {
        cache(FP_CACHE_NAME).evict(key);
        cache(RESP_CACHE_NAME).evict(key);
    }

    private Cache cache(String name) {
        Cache cache = cacheManager.getCache(name);
        if (cache == null) {
            throw new IllegalStateException("未配置幂等缓存: " + name);
        }
        return cache;
    }
}
