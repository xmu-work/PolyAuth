package com.polyauth.service.port.permission;

import com.polyauth.service.port.api.ApiData;

import java.util.List;

/**
 * 前端权限树与 API 映射用例契约。
 */
public interface PermissionUseCase {

    PermissionData createPermission(Long systemId, Long parentId, String permissionCode,
                                    String permissionName, String permissionType,
                                    String routePath, String action, Integer sortNo);

    PermissionData getPermission(Long permissionId);

    List<? extends PermissionData> listPermissions(Long systemId);

    ApiData bindApi(Long permissionId, Long apiId);

    void unbindApi(Long permissionId, Long apiId);

    List<? extends ApiData> getPermissionApis(Long permissionId);
}
