/* 文件说明：ReplayGuard业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.openapi;

/**
 * 开放 API nonce 防重放存储。
 *
 * <p>记录已使用过的 (接入系统, nonce)，TTL 内重复出现即判定为重放。
 */
public interface ReplayGuard {

    /**
     * 尝试占用 nonce。
     *
     * @return true 表示首次使用（通过），false 表示已被使用（重放）
     */
    boolean tryUse(String appId, String nonce);
}