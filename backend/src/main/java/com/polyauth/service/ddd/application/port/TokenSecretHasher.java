/* 文件说明：声明 TokenSecretHasher 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 令牌不可逆摘要端口。
 */
public interface TokenSecretHasher {

    /**
     * 计算哈希并返回处理结果。
     */
    String hash(String value);
}
