/* 文件说明：OrganizationVO 接口数据模型，用于在 HTTP 边界传递组织相关字段。 */

package com.polyauth.api.admin.vo;

import com.polyauth.service.port.organization.OrganizationData;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 组织节点 API 响应视图。
 */
@Data
public class OrganizationVO {

    private Long id;
    private Long parentId;
    private String ancestors;
    private String orgCode;
    private String orgName;
    private String orgType;
    private Integer orgLevel;
    private Long leaderUserId;
    private Integer sortNo;
    private String status;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * 将端口组织模型转换为 VO。
     */
    public static OrganizationVO from(OrganizationData org) {
        OrganizationVO vo = new OrganizationVO();
        vo.setId(org.getId());
        vo.setParentId(org.getParentId());
        vo.setAncestors(org.getAncestors());
        vo.setOrgCode(org.getOrgCode());
        vo.setOrgName(org.getOrgName());
        vo.setOrgType(org.getOrgType());
        vo.setOrgLevel(org.getOrgLevel());
        vo.setLeaderUserId(org.getLeaderUserId());
        vo.setSortNo(org.getSortNo());
        vo.setStatus(org.getStatus());
        vo.setIsDeleted(org.getIsDeleted());
        vo.setCreatedAt(org.getCreatedAt());
        vo.setUpdatedAt(org.getUpdatedAt());
        return vo;
    }
}
