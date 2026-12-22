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

    @BeforeEach
    void setUp() {
        cacheManager = new ConcurrentMapCacheManager(
                "idempotencyFingerprint", "idempotencyResponse");
        store = new RedisIdempotencyStore(cacheManager);
    }

    @Test
    void acquiringNewKeyClearsStaleResponse() {
        cacheManager.getCache("idempotencyResponse").put("key", "old-response");

        assertEquals(IdempotencyStore.Status.ACQUIRED, store.acquire("key", "fingerprint", 60));
        assertEquals(null, store.getResponse("key"));
    }

    @Test
    void existingFingerprintWithResponseIsCompleted() {
        store.acquire("key", "fingerprint", 60);
        store.complete("key", 201, "body", 60);

        assertEquals(IdempotencyStore.Status.COMPLETED, store.acquire("key", "fingerprint", 60));
        assertEquals("201\nbody", store.getResponse("key"));
    }

    @Test
    void differentFingerprintConflicts() {
        store.acquire("key", "old", 60);

        assertEquals(IdempotencyStore.Status.CONFLICT, store.acquire("key", "new", 60));
    }

    @Test
    void releaseRemovesFingerprintAndResponse() {
        store.acquire("key", "fingerprint", 60);
        store.complete("key", 201, "body", 60);

        store.release("key");

        assertEquals(IdempotencyStore.Status.ACQUIRED, store.acquire("key", "new", 60));
        assertEquals(null, store.getResponse("key"));
    }
}
