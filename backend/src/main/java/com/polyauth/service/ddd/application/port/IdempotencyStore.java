/* 文件说明：声明 IdempotencyStore 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 写请求幂等存储端口。
 */
public interface IdempotencyStore {

    /**
     * 幂等键处理状态。
     */
    enum Status {
        ACQUIRED,
        IN_PROGRESS,
        COMPLETED,
        CONFLICT
    }

    /**
     * 封装 acquire 对应的辅助计算、转换或状态操作。
     */
    Status acquire(String key, String fingerprint, long ttlSeconds);

    /**
     * 封装 complete 对应的辅助计算、转换或状态操作。
     */
    void complete(String key, int status, String response, long ttlSeconds);

    /**
     * 获取响应。
     */
    String getResponse(String key);

    /**
     * 封装 release 对应的辅助计算、转换或状态操作。
     */
    void release(String key);
}
