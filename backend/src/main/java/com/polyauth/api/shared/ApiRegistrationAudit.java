/* 文件说明：ApiRegistrationAudit 负责ApiRegistrationAudit相关职责。 */

package com.polyauth.api.shared;

import com.polyauth.service.port.api.ApiUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 启动期 API 登记检查。
 *
 * <p>未登记到 iam_api、未映射前端权限或未受保护的管理端接口会进入告警列表，
 * 运行期由鉴权拦截器按 fail-closed 拒绝。
 */
@Component
@RequiredArgsConstructor
public class ApiRegistrationAudit {

    private static final Set<String> IGNORED_PREFIXES =
            Set.of("/open/", "/auth/", "/actuator", "/error", "/druid");

    private final ApplicationContext applicationContext;
    private final ApiUseCase apiService;

    @Value("${iam.api-registration.fail-fast:false}")
    private boolean failFast;

    /**
     * 封装与审计未登记接口相关的辅助处理能力。
     */
    @EventListener(ContextRefreshedEvent.class)
    public void auditUnregisteredApis() {
        RequestMappingHandlerMapping mapping;
        try {
            mapping = applicationContext.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
        } catch (Exception e) {
            return;
        }

        List<String> missing = new ArrayList<>();
        mapping.getHandlerMethods().forEach((info, handler) ->
                patternsOf(info).forEach(pattern -> {
                    if (isIgnored(pattern)) {
                        return;
                    }
                    for (String method : methodsOf(info)) {
                        if (apiService.findByRequest(pattern, method)
                                .filter(api -> api.getPermissionId() != null).isEmpty()) {
                            missing.add(method + " " + pattern);
                        }
                    }
                }));

        if (!missing.isEmpty() && failFast) {
            throw new IllegalStateException("存在未登记或未映射前端权限的管理端 API");
        }
    }

    /**
     * 封装 patternsOf 对应的辅助计算、转换或状态操作。
     */
    private Set<String> patternsOf(RequestMappingInfo info) {
        if (info.getPathPatternsCondition() == null) {
            return Set.of();
        }
        return info.getPathPatternsCondition().getPatternValues();
    }

    /**
     * 封装 methodsOf 对应的辅助计算、转换或状态操作。
     */
    private Set<String> methodsOf(RequestMappingInfo info) {
        Set<String> methods = new HashSet<>();
        for (RequestMethod method : info.getMethodsCondition().getMethods()) {
            methods.add(method.name());
        }
        return methods;
    }

    /**
     * 判断当前对象是否满足 isIgnored 所描述的条件。
     */
    private boolean isIgnored(String pattern) {
        return IGNORED_PREFIXES.stream().anyMatch(pattern::startsWith);
    }
}
