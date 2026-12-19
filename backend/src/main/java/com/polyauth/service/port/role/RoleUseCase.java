package com.polyauth.service.port.role;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 角色、授权、继承与互斥用例契约。
 */
public interface RoleUseCase {

    RoleData createRole(String roleCode, String roleName, String roleType, String description);

    RoleData createRole(String roleCode, String roleName, String roleType, String description,
                        Long parentId);

    RoleData createRole(String roleCode, String roleName, String roleType, String description,
                        List<Long> parentIds);

    RoleData updateRole(Long roleId, String roleName, String description, String status,
                        Long parentId, Long operatorId);

    RoleData updateRole(Long roleId, String roleName, String description, String status,
                        List<Long> parentIds, Long operatorId);

    void deleteRole(Long roleId, Long operatorId);

    List<Long> getParentIds(Long roleId);

    Map<Long, List<Long>> getParentIds(Collection<Long> roleIds);

    void bindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId);

    void unbindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId);

    List<Long> listRoleExclusions(Long roleId);

    RoleData getRole(Long roleId);

    List<? extends RoleData> listRoles();

    RoleGrantData grantRole(Long userId, Long roleId, LocalDateTime expireTime,
                            Long grantBy, String grantReason);

    void grantRoles(Long userId, List<Long> roleIds, LocalDateTime expireTime,
                    Long grantBy, String grantReason);

    void revokeRole(Long userId, Long roleId, Long operatorId);

    void revokeAllRoles(Long userId);

    void revokeAllRoles(Long userId, Long operatorId);

    List<? extends RoleGrantData> getUserRoles(Long userId);

    List<? extends RoleGrantData> getRoleUsers(Long roleId);

    void bindRolePermissions(Long roleId, List<Long> permissionIds,
                             String allowedAction, Long createdBy);

    void unbindRolePermissions(Long roleId, List<Long> permissionIds, Long operatorId);

    List<? extends RolePermissionData> getRolePermissions(Long roleId);
}
