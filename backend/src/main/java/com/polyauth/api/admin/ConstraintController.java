/* 文件说明：约束控制器，提供管理端 HTTP 接口适配、输入校验和统一响应封装。 */

package com.polyauth.api.admin;

import com.polyauth.api.admin.dto.RelationConstraintDTO;
import com.polyauth.api.shared.AuthInterceptor;
import com.polyauth.api.shared.Result;
import com.polyauth.service.functional.constraint.RelationScope;
import com.polyauth.service.port.constraint.RelationConstraintData;
import com.polyauth.service.port.constraint.RelationConstraintUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * RBAC2 关系约束资源控制器。
 *
 * <p>约束同时作用于“用户-角色”和“角色-权限”两个关系域；
 * 结构化与 DDD 后端通过同一个端口提供一致契约。
 */
@Validated
@RestController
@RequestMapping("/constraints")
@RequiredArgsConstructor
public class ConstraintController {

    private final RelationConstraintUseCase constraintUseCase;

    /**
     * 查询约束，可按关系域过滤。
     */
    @GetMapping
    public Result<List<RelationConstraintData>> list(
            @RequestParam(required = false)
            RelationScope scope) {
        return Result.success(constraintUseCase.list(scope));
    }

    /**
     * 新建基数、互斥或共现约束。
     */
    @PostMapping
    public Result<RelationConstraintData> create(
            @Valid
            @RequestBody
            RelationConstraintDTO dto,
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID)
            Long operatorId) {
        return Result.success(constraintUseCase.create(
                dto.getConstraintType(), dto.getRelationScope(), dto.getSubjectId(),
                dto.getItemIds(), dto.getMinCount(), dto.getMaxCount(),
                dto.getDescription(), operatorId));
    }

    /**
     * 删除约束。
     */
    @DeleteMapping("/{constraintId}")
    public Result<Void> delete(
            @PathVariable
            @Positive
            Long constraintId,
            @RequestAttribute(AuthInterceptor.ATTR_USER_ID)
            Long operatorId) {
        constraintUseCase.delete(constraintId, operatorId);
        return Result.success();
    }
}
