/* 文件说明：AuthenticatedSession 负责AuthenticatedSession相关职责。 */

package com.polyauth.service.port.auth;

/**
 * 已认证会话上下文。
 *
 * @param userId     本地用户 ID
 * @param systemCode 当前访问的目标系统
 */
public record AuthenticatedSession(Long userId, String systemCode) {
}
