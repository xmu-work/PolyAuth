/* 文件说明：声明 ReplayGuard 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 开放 API nonce 防重放端口。
 */
public interface ReplayGuard {

    /**
     * 封装 tryUse 对应的辅助计算、转换或状态操作。
     */
    boolean tryUse(String appId, String nonce);
}
