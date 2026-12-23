/* 文件说明：IdentityUseCase 负责身份相关职责。 */

package com.polyauth.service.port.identity;

import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 统一身份对外用例契约（8 个统一身份接口 + 审计日志）。
 */
public interface IdentityUseCase {

    /**
     * 获取当前用户。
     */
    IdentityProfile getCurrentUser(Long userId, String systemCode);

    /**
     * 判断权限编码条件是否成立。
     */
    boolean hasPermissionCode(Long userId, String systemCode, String permissionCode);

    /**
     * 封装与页面部门相关的辅助处理能力。
     */
    IdentityPageSlice<IdentityDepartmentData> pageDepartments(
            String keyword, Long parentId, int page, int pageSize);

    /**
     * 判断接口操作条件是否成立。
     */
    boolean hasApiOperation(Long userId, String systemCode, String operationId);

    /**
     * 封装与页面部门用户相关的辅助处理能力。
     */
    IdentityPageSlice<IdentityDepartmentUserData> pageDepartmentUsers(
            Long departmentId, String keyword, int page, int pageSize);

    /**
     * 查找用户。
     */
    IdentityUserData lookupUser(Long operatorId, String systemCode, String identityUserId);

    /**
     * 封装与页面审计日志相关的辅助处理能力。
     */
    IdentityPageSlice<IdentityAuditLogData> pageAuditLogs(
            Long operatorId, String systemCode, String actor, Long actorId,
            String target, OffsetDateTime from, OffsetDateTime to, int page, int pageSize);

    /**
     * 写入审计日志。
     */
    IdentityAuditLogData writeAuditLog(
            Long userId, String systemCode, String requestId, String type,
            String objectType, String objectId, String target,
            Map<String, Object> before, Map<String, Object> after, String clientIp);
}
