/* 文件说明：PermissionUseCase 负责权限相关职责。 */

package com.polyauth.service.port.permission;

import com.polyauth.service.port.api.ApiData;

import java.util.List;

/**
 * 前端权限树与 API 映射用例契约。
 */
public interface PermissionUseCase {

    /**
     * 创建权限。
     */
    PermissionData createPermission(Long systemId, Long parentId, String permissionCode,
                                    String permissionName, String permissionType,
                                    String routePath, String action, Integer sortNo);

    /**
     * 获取权限。
     */
    PermissionData getPermission(Long permissionId);

    /**
     * 查询权限。
     */
    List<? extends PermissionData> listPermissions(Long systemId);

    /**
     * 绑定接口。
     */
    ApiData bindApi(Long permissionId, Long apiId);

    /**
     * 解绑接口。
     */
    void unbindApi(Long permissionId, Long apiId);

    /**
     * 获取权限接口。
     */
    List<? extends ApiData> getPermissionApis(Long permissionId);
}
