/* 文件说明：自动化测试：验证RedisIdempotencyStore相关行为与边界约束。 */

package com.polyauth.infrastructure.cache;

import com.polyauth.service.structured.idempotency.IdempotencyStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RedisIdempotencyStoreTest {

    private CacheManager cacheManager;
    private RedisIdempotencyStore store;

    /**
     * 初始化每个测试所需的公共对象、夹具和依赖。
     */
    @BeforeEach
    void setUp() {
        cacheManager = new ConcurrentMapCacheManager(
                "idempotencyFingerprint", "idempotencyResponse");
        store = new RedisIdempotencyStore(cacheManager);
    }

    /**
     * 验证“acquiringNewKeyClearsStaleResponse”所描述的业务场景。
     */
    @Test
    void acquiringNewKeyClearsStaleResponse() {
        cacheManager.getCache("idempotencyResponse").put("key", "old-response");

        assertEquals(IdempotencyStore.Status.ACQUIRED, store.acquire("key", "fingerprint", 60));
        assertEquals(null, store.getResponse("key"));
    }

    /**
     * 验证“existingFingerprintWithResponseIsCompleted”所描述的业务场景。
     */
    @Test
    void existingFingerprintWithResponseIsCompleted() {
        store.acquire("key", "fingerprint", 60);
        store.complete("key", 201, "body", 60);

        assertEquals(IdempotencyStore.Status.COMPLETED, store.acquire("key", "fingerprint", 60));
        assertEquals("201\nbody", store.getResponse("key"));
    }

    /**
     * 验证“differentFingerprintConflicts”所描述的业务场景。
     */
    @Test
    void differentFingerprintConflicts() {
        store.acquire("key", "old", 60);

        assertEquals(IdempotencyStore.Status.CONFLICT, store.acquire("key", "new", 60));
    }

    /**
     * 验证释放幂等键时会同时清理指纹与响应，并允许后续重新获取。
     */
    @Test
    void releaseRemovesFingerprintAndResponse() {
        store.acquire("key", "fingerprint", 60);
        store.complete("key", 201, "body", 60);

        store.release("key");

        assertEquals(IdempotencyStore.Status.ACQUIRED, store.acquire("key", "new", 60));
        assertEquals(null, store.getResponse("key"));
    }
}
