/* 文件说明：OpenApi控制器，提供管理端 HTTP 接口适配、输入校验和统一响应封装。 */

package com.polyauth.api.openapi;

import com.polyauth.service.port.decision.DecisionUseCase;
import com.polyauth.api.shared.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/**
 * 开放 API 控制器（供接入子系统/网关调用）。
 *
 * <p>统一身份 API 权限由 {@code /auth/api-permissions/{operationId}} 提供；
 * 本控制器只提供功能权限集合读取。
 */
@RestController
@Validated
@RequestMapping("/open")
@RequiredArgsConstructor
public class OpenApiController {

    private final DecisionUseCase decisionService;

    /**
     * 封装与权限相关的辅助处理能力。
     */
    @GetMapping("/permissions")
    public Result<Set<Long>> permissions(HttpServletRequest request,
                                         @RequestParam
                                         @Positive
                                         Long userId,
                                         @RequestParam
                                         @NotBlank
                                         @Size(max = 64)
                                         String systemCode) {
        OpenApiAuth.requireUserScope(request, userId);
        return Result.success(decisionService.getUserPermissions(userId, systemCode));
    }

}
