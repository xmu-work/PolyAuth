/* 文件说明：系统控制器，提供管理端 HTTP 接口适配、输入校验和统一响应封装。 */

package com.polyauth.api.admin;

import com.polyauth.service.port.system.SystemUseCase;
import com.polyauth.api.shared.Result;
import com.polyauth.api.admin.vo.SystemVO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 多系统资源控制器。只暴露 {@code /systems} 资源。
 */
@Validated
@RestController
@RequestMapping("/systems")
@RequiredArgsConstructor
public class SystemController {

    private final SystemUseCase systemService;
    /**
     * 注册新的资源或组件并保存登记信息。
     */
    @PostMapping
    public Result<SystemVO> register(
            @RequestParam
            @NotBlank
            @Size(max = 64)
            @Pattern(regexp = "[A-Z][A-Z0-9_-]{1,63}")
            String systemCode,
            @RequestParam
            @NotBlank
            @Size(max = 128)
            String systemName,
            @RequestParam(required = false)
            @Size(max = 500)
            String description) {
        return Result.success(SystemVO.from(
                systemService.registerSystem(systemCode, systemName, description)));
    }

    /**
     * 查询并返回符合条件的业务数据。
     */
    @GetMapping
    public Result<List<SystemVO>> list() {
        return Result.success(systemService.listSystems().stream()
                .map(SystemVO::from)
                .toList());
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    @GetMapping("/{systemId}")
    public Result<SystemVO> get(
            @PathVariable
            @Positive
            Long systemId) {
        return Result.success(SystemVO.from(systemService.getSystem(systemId)));
    }
}
