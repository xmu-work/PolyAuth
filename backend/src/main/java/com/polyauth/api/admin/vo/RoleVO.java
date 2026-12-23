/* 文件说明：RoleVO 接口数据模型，用于在 HTTP 边界传递角色相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.role.RoleData;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色 API 响应视图。
 */
@Data
public class RoleVO {

    private Long id;
    private String roleCode;
    private String roleName;
    private String roleType;
    private Long parentId;
    private List<Long> parentIds;
    private String status;
    private String description;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Long createdBy;
    private Long updatedBy;

    /**
     * 将端口角色模型转换为 VO。
     */
    public static RoleVO from(RoleData role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setRoleCode(role.getRoleCode());
        vo.setRoleName(role.getRoleName());
        vo.setRoleType(role.getRoleType());
        vo.setParentId(role.getParentId());
        vo.setStatus(role.getStatus());
        vo.setDescription(role.getDescription());
        vo.setIsDeleted(role.getIsDeleted());
        vo.setCreatedAt(role.getCreatedAt());
        vo.setUpdatedAt(role.getUpdatedAt());
        vo.setCreatedBy(role.getCreatedBy());
        vo.setUpdatedBy(role.getUpdatedBy());
        vo.setParentIds(role.getParentId() == null
                ? List.of() : List.of(role.getParentId()));
        return vo;
    }

    /**
     * 将端口角色模型与多继承父角色转换为 VO。
     */
    public static RoleVO from(RoleData role, List<Long> parentIds) {
        RoleVO vo = from(role);
        vo.setParentIds(parentIds == null ? List.of() : List.copyOf(parentIds));
        return vo;
    }
}
