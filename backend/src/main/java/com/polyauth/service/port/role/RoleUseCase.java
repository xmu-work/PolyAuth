/* 文件说明：RoleUseCase 负责角色相关职责。 */

package com.polyauth.service.port.role;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 角色、授权、继承与互斥用例契约。
 */
public interface RoleUseCase {

    /**
     * 创建角色。
     */
    RoleData createRole(String roleCode, String roleName, String roleType, String description);

    /**
     * 创建角色。
     */
    RoleData createRole(String roleCode, String roleName, String roleType, String description,
                        Long parentId);

    /**
     * 创建角色。
     */
    RoleData createRole(String roleCode, String roleName, String roleType, String description,
                        List<Long> parentIds);

    /**
     * 更新角色。
     */
    RoleData updateRole(Long roleId, String roleName, String description, String status,
                        Long parentId, Long operatorId);

    /**
     * 更新角色。
     */
    RoleData updateRole(Long roleId, String roleName, String description, String status,
                        List<Long> parentIds, Long operatorId);

    /**
     * 删除角色。
     */
    void deleteRole(Long roleId, Long operatorId);

    /**
     * 获取上级标识。
     */
    List<Long> getParentIds(Long roleId);

    /**
     * 获取上级标识。
     */
    Map<Long, List<Long>> getParentIds(Collection<Long> roleIds);

    /**
     * 封装 bindRoleExclusion 对应的辅助计算、转换或状态操作。
     */
    void bindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId);

    /**
     * 封装 unbindRoleExclusion 对应的辅助计算、转换或状态操作。
     */
    void unbindRoleExclusion(Long roleId, Long excludedRoleId, Long operatorId);

    /**
     * 查询并返回符合条件的业务数据。
     */
    List<Long> listRoleExclusions(Long roleId);

    /**
     * 获取角色。
     */
    RoleData getRole(Long roleId);

    /**
     * 查询角色。
     */
    List<? extends RoleData> listRoles();

    /**
     * 授予角色。
     */
    RoleGrantData grantRole(Long userId, Long roleId, LocalDateTime expireTime,
                            Long grantBy, String grantReason);

    /**
     * 授予角色。
     */
    void grantRoles(Long userId, List<Long> roleIds, LocalDateTime expireTime,
                    Long grantBy, String grantReason);

    /**
     * 撤销角色。
     */
    void revokeRole(Long userId, Long roleId, Long operatorId);

    /**
     * 撤销全部角色。
     */
    void revokeAllRoles(Long userId);

    /**
     * 撤销全部角色。
     */
    void revokeAllRoles(Long userId, Long operatorId);

    /**
     * 获取用户角色。
     */
    List<? extends RoleGrantData> getUserRoles(Long userId);

    /**
     * 获取角色用户。
     */
    List<? extends RoleGrantData> getRoleUsers(Long roleId);

    /**
     * 绑定角色权限。
     */
    void bindRolePermissions(Long roleId, List<Long> permissionIds,
                             String allowedAction, Long createdBy);

    /**
     * 解绑角色权限。
     */
    void unbindRolePermissions(Long roleId, List<Long> permissionIds, Long operatorId);

    /**
     * 获取角色权限。
     */
    List<? extends RolePermissionData> getRolePermissions(Long roleId);
}
