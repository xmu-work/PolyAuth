/* 文件说明：FullpowerPermissionHandler 负责处理 Fullpower 权限查询接口的请求与响应。 */

package com.polyauth.service.fullpower.functional;

import com.polyauth.service.fullpower.repository.FullpowerPermissionReadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 函数式 WebFlux 处理器：只做参数校验与响应组装，查询逻辑在 R2DBC 仓储。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.fullpower.enabled", havingValue = "true")
public class FullpowerPermissionHandler {

    private final FullpowerPermissionReadRepository readRepository;

    /**
     * 查询用户在目标系统内的权限列表。
     */
    public Mono<ServerResponse> permissions(ServerRequest request) {
        Long userId = parseLong(request.queryParam("userId").orElse(null));
        if (userId == null) {
            return badRequest("userId 必须为正整数");
        }
        String systemCode = request.queryParam("systemCode").orElse("ADMIN");
        return readRepository.findPermissions(userId, systemCode)
                .collectList()
                .flatMap(items -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("userId", userId);
                    body.put("systemCode", systemCode);
                    body.put("permissions", items);
                    return ServerResponse.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(body);
                });
    }

    /**
     * 高频权限判定。
     */
    public Mono<ServerResponse> check(ServerRequest request) {
        Long userId = parseLong(request.queryParam("userId").orElse(null));
        String permissionCode = request.queryParam("permissionCode").orElse(null);
        if (userId == null || permissionCode == null || permissionCode.isBlank()) {
            return badRequest("userId 与 permissionCode 不能为空");
        }
        String systemCode = request.queryParam("systemCode").orElse("ADMIN");
        return readRepository.hasPermission(userId, systemCode, permissionCode)
                .flatMap(allowed -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of(
                                "userId", userId,
                                "systemCode", systemCode,
                                "permissionCode", permissionCode,
                                "allowed", allowed)));
    }

    /**
     * 查询用户有效角色编码。
     */
    public Mono<ServerResponse> roleCodes(ServerRequest request) {
        Long userId = parseLong(request.pathVariable("userId"));
        if (userId == null) {
            return badRequest("userId 必须为正整数");
        }
        return readRepository.findRoleCodes(userId)
                .collectList()
                .flatMap(roles -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(Map.of(
                                "userId", userId,
                                "roles", roles)));
    }

    /**
     * 封装 badRequest 对应的辅助计算、转换或状态操作。
     */
    private Mono<ServerResponse> badRequest(String message) {
        return ServerResponse.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("message", message));
    }

    /**
     * 解析输入内容并转换为结构化结果。
     */
    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            long parsed = Long.parseLong(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
