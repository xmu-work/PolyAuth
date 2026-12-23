/* 文件说明：PermissionCacheComponent 属于基础设施实现，负责PermissionCacheComponent相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 业务分布式锁组件（M10 基础设施）。
 *
 * <p>通过 Spring Cache 抽象访问缓存后端（生产为 Redis，本地为 simple），
 * 使用 {@code putIfAbsent} 的原子语义实现互斥锁；锁值保存随机 owner token，
 * 释放时仅当锁值等于持有者 token 才删除。
 */
@Component
public class PermissionCacheComponent {

    private static final String LOCK_CACHE_NAME = "businessLocks";

    private final CacheManager cacheManager;

    @Value("${permission.lock-prefix:iam:lock}")
    private String lockPrefix;

    /**
     * 创建 PermissionCacheComponent 实例并完成对象初始化。
     */
    public PermissionCacheComponent(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    /**
     * 尝试获取分布式锁。
     *
     * @param lockKey        锁键（如 role:grant:user:1）
     * @param timeoutSeconds 兼容保留参数；锁有效期由 Spring Cache 的全局 TTL 配置决定
     * @return 获取成功返回 owner token（释放时须回传），失败返回 null
     */
    public String tryLock(String lockKey, long timeoutSeconds) {
        String key = lockPrefix + ":" + lockKey;
        String ownerToken = UUID.randomUUID().toString();
        Cache.ValueWrapper existing = lockCache().putIfAbsent(key, ownerToken);
        return existing == null ? ownerToken : null;
    }

    /**
     * 释放分布式锁，只释放自己持有的锁。
     *
     * @param ownerToken {@link #tryLock} 返回的持有者 token
     * @return 是否成功释放
     */
    public boolean unlock(String lockKey, String ownerToken) {
        if (ownerToken == null) {
            return false;
        }
        String key = lockPrefix + ":" + lockKey;
        Cache cache = lockCache();
        Cache.ValueWrapper current = cache.get(key);
        if (current == null || !ownerToken.equals(current.get())) {
            return false;
        }
        cache.evict(key);
        return true;
    }

    /**
     * 获取业务锁所使用的 Spring Cache。
     */
    private Cache lockCache() {
        Cache cache = cacheManager.getCache(LOCK_CACHE_NAME);
        if (cache == null) {
            throw new IllegalStateException("未配置业务锁缓存: " + LOCK_CACHE_NAME);
        }
        return cache;
    }
}
