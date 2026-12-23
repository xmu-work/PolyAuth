/* 文件说明：PermissionVO 接口数据模型，用于在 HTTP 边界传递权限相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.permission.PermissionData;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 前端菜单/按钮权限 API 响应视图。
 */
@Data
public class PermissionVO {

    private Long id;
    private Long systemId;
    private Long parentId;
    private String permissionCode;
    private String permissionName;
    private String permissionType;
    private String routePath;
    private String action;
    private Integer sortNo;
    private String status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 将端口权限模型转换为 VO。
     */
    public static PermissionVO from(PermissionData permission) {
        PermissionVO vo = new PermissionVO();
        vo.setId(permission.getId());
        vo.setSystemId(permission.getSystemId());
        vo.setParentId(permission.getParentId());
        vo.setPermissionCode(permission.getPermissionCode());
        vo.setPermissionName(permission.getPermissionName());
        vo.setPermissionType(permission.getPermissionType());
        vo.setRoutePath(permission.getRoutePath());
        vo.setAction(permission.getAction());
        vo.setSortNo(permission.getSortNo());
        vo.setStatus(permission.getStatus());
        vo.setIsDeleted(permission.getIsDeleted());
        vo.setCreatedAt(permission.getCreatedAt());
        vo.setUpdatedAt(permission.getUpdatedAt());
        return vo;
    }
}
