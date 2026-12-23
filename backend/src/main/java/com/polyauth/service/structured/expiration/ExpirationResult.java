/* 文件说明：Expiration业务服务，实现对应模块的结构化业务规则与事务编排。 */

package com.polyauth.service.structured.expiration;

/**
 * 到期回收数量结果。
 *
 * @param userRoles 回收的用户角色授权数量
 */
public record ExpirationResult(int userRoles) {
}
