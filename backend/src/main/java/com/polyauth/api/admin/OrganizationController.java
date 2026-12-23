/* 文件说明：组织控制器，提供管理端 HTTP 接口适配、输入校验和统一响应封装。 */

package com.polyauth.api.admin;

import com.polyauth.service.port.organization.OrganizationUseCase;
import com.polyauth.api.shared.Result;
import com.polyauth.api.shared.AuthInterceptor;
import com.polyauth.api.admin.dto.UpdateOrganizationDTO;
import com.polyauth.api.admin.vo.OrganizationVO;
import jakarta.validation.constraints.Max;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分层组织部门资源控制器。
 */
@Validated
@RestController
@RequestMapping("/organizations")
@RequiredArgsConstructor
public class OrganizationController {

    private final OrganizationUseCase organizationService;

    /**
     * 创建新的业务对象并返回创建结果。
     */
    @PostMapping
    public Result<OrganizationVO> create(
            @RequestParam
            @NotBlank
            @Size(max = 64)
            String orgCode,
            @RequestParam
            @NotBlank
            @Size(max = 128)
            String orgName,
            @RequestParam
            @NotBlank
            @Pattern(regexp = "HQ|BRANCH|DEPT|PROJECT")
            String orgType,
            @RequestParam
            @NotNull
            @Min(1)
            @Max(4)
            Integer orgLevel,
            @RequestParam(required = false)
            @Positive
            Long parentId,
            @RequestParam(required = false)
            @Min(0)
            @Max(9999)
            Integer sortNo) {
        return Result.success(OrganizationVO.from(organizationService.createOrg(
                orgCode, orgName, orgType, orgLevel, parentId, sortNo)));
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @GetMapping("/{orgId}")
    public Result<OrganizationVO> get(
            @PathVariable
            @Positive
            Long orgId) {
        return Result.success(OrganizationVO.from(organizationService.getOrg(orgId)));
    }

    /**
     * 封装与树相关的辅助处理能力。
     */
    @GetMapping
    public Result<List<OrganizationVO>> tree(
            @RequestParam(required = false)
            @Positive
            Long rootId) {
        return Result.success(organizationService.getOrgTree(rootId).stream()
                .map(OrganizationVO::from)
                .toList());
    }

    /**
     * 封装 children 对应的辅助计算、转换或状态操作。
     */
    @GetMapping("/{orgId}/children")
    public Result<List<OrganizationVO>> children(
            @PathVariable
            @Positive
            Long orgId) {
        return Result.success(organizationService.getChildren(orgId).stream()
                .map(OrganizationVO::from)
                .toList());
    }

    /**
     * 封装 move 对应的辅助计算、转换或状态操作。
     */
    @PutMapping("/{orgId}/parent")
    public Result<OrganizationVO> move(
            @PathVariable
            @Positive
            Long orgId,
            @RequestParam
            @NotNull
            @Positive
            Long newParentId) {
        return Result.success(OrganizationVO.from(
                organizationService.moveOrg(orgId, newParentId)));
    }

    /**
     * 修改组织名称、排序、负责人和启停状态。
     */
    @PutMapping("/{orgId}")
    public Result<OrganizationVO> update(
            @PathVariable
            @Positive
            Long orgId,
            @Valid
            UpdateOrganizationDTO dto,
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID)
            Long operatorId) {
        return Result.success(OrganizationVO.from(
                organizationService.updateOrg(orgId, dto.getOrgName(), dto.getSortNo(),
                        dto.getLeaderUserId(), dto.getStatus(), operatorId)));
    }
}
