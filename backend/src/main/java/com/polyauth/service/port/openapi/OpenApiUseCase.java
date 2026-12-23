/* 文件说明：OpenApiUseCase 负责OpenApi相关职责。 */

package com.polyauth.service.port.openapi;

/**
 * 开放 API 签名校验用例契约。
 */
public interface OpenApiUseCase {

    /**
     * 验证目标条件并在不满足时拒绝当前操作。
     */
    void verify(String appId, String timestamp, String nonce, String signature);
}
