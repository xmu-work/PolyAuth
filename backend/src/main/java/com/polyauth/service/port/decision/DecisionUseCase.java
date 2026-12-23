/* 文件说明：DecisionUseCase 负责鉴权决策相关职责。 */

package com.polyauth.service.port.decision;

import java.util.Set;

/**
 * 权限判定用例契约（PDP）。
 */
public interface DecisionUseCase {

    /**
     * 判断权限条件是否成立。
     */
    boolean hasPermission(Long userId, String systemCode, Long permissionId);

    /**
     * 获取用户权限。
     */
    Set<Long> getUserPermissions(Long userId, String systemCode);

    /**
     * 获取用户角色编码。
     */
    Set<String> getUserRoleCodes(Long userId);
}
