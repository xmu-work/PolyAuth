/* 文件说明：LocalReplayGuard 属于基础设施实现，负责LocalReplayGuard相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.cache;

import com.polyauth.service.ddd.application.port.ReplayGuard;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单副本 OOP 后端的进程内 nonce 防重放实现。
 */
@Component
public class LocalReplayGuard implements ReplayGuard {

    private final Map<String, Instant> nonces = new ConcurrentHashMap<>();

    @Value("${open-api.nonce-ttl:300}")
    private long nonceTtlSeconds;

    /**
     * 封装 tryUse 对应的辅助计算、转换或状态操作。
     */
    @Override
    public boolean tryUse(String appId, String nonce) {
        Instant now = Instant.now();
        nonces.entrySet().removeIf(
                entry -> !entry.getValue().isAfter(now));
        String key = appId + ":" + nonce;
        Instant expiresAt = now.plusSeconds(nonceTtlSeconds);
        return nonces.putIfAbsent(key, expiresAt) == null;
    }
}
