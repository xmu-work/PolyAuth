/* 文件说明：自动化测试：验证MenuSwitchLogging相关行为与边界约束。 */

package com.polyauth.infrastructure.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.polyauth.service.port.identity.IdentityUseCase;
import com.polyauth.service.port.auth.AuthUseCase;
import com.polyauth.api.identity.IdentityAuthController;
import com.polyauth.api.shared.RequestIdFilter;
import com.polyauth.api.shared.AuthInterceptor;
import com.polyauth.api.identity.vo.PermissionCheckVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 验证 OOP 后端菜单切换时的 HTTP 摘要与权限码判定日志。
 */
class MenuSwitchLoggingTest {

    private final List<Runnable> cleanups = new ArrayList<>();

    /**
     * 封装 tearDown 对应的辅助计算、转换或状态操作。
     */
    @AfterEach
    void tearDown() {
        for (int i = cleanups.size() - 1; i >= 0; i--) {
            cleanups.get(i).run();
        }
        cleanups.clear();
    }

    /**
     * 验证“RequestIdFilter 输出带 requestId 与用户上下文的 INFO HTTP 摘要且不泄露敏感查询串”场景。
     */
    @Test
    @DisplayName("RequestIdFilter 输出带 requestId 与用户上下文的 INFO HTTP 摘要且不泄露敏感查询串")
    void requestIdFilterLogsHttpSummaryWithoutQueryString() throws Exception {
        ListAppender<ILoggingEvent> appender = attachAppender(RequestIdFilter.class, Level.INFO);
        RequestIdFilter filter = new RequestIdFilter();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/permissions/MENU_HOME");
        request.setContextPath("/api/v1");
        request.setQueryString("token=secret-jwt&phone=13800138000");
        request.addHeader(RequestIdFilter.HEADER, "req-oop-menu-home");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            req.setAttribute(AuthInterceptor.ATTR_USERNAME, "admin");
            req.setAttribute(AuthInterceptor.ATTR_SYSTEM_CODE, "ADMIN");
            ((MockHttpServletResponse) res).setStatus(200);
        });

        assertThat(appender.list).hasSize(1);
        ILoggingEvent event = appender.list.get(0);
        assertThat(event.getLevel()).isEqualTo(Level.INFO);
        assertThat(event.getMDCPropertyMap()).containsEntry("requestId", "req-oop-menu-home");
        assertThat(event.getFormattedMessage())
                .contains("http method=GET")
                .contains("uri=/api/v1/auth/permissions/MENU_HOME")
                .contains("status=200")
                .contains("user=admin")
                .contains("system=ADMIN")
                .contains("elapsedMs=")
                .doesNotContain("secret-jwt")
                .doesNotContain("13800138000")
                .doesNotContain("token=");
    }

    /**
     * 验证“RequestIdFilter 跳过健康检查路径且 OPTIONS 预检不输出 INFO”场景。
     */
    @Test
    @DisplayName("RequestIdFilter 跳过健康检查路径且 OPTIONS 预检不输出 INFO")
    void requestIdFilterSkipsActuatorAndOptionsInfoLogs() throws Exception {
        ListAppender<ILoggingEvent> appender = attachAppender(RequestIdFilter.class, Level.INFO);
        RequestIdFilter filter = new RequestIdFilter();

        MockHttpServletRequest actuator = new MockHttpServletRequest("GET", "/api/v1/actuator/health");
        actuator.setContextPath("/api/v1");
        filter.doFilter(actuator, new MockHttpServletResponse(), (req, res) -> {
        });

        MockHttpServletRequest preflight = new MockHttpServletRequest("OPTIONS", "/api/v1/auth/permissions/MENU_HOME");
        preflight.setContextPath("/api/v1");
        filter.doFilter(preflight, new MockHttpServletResponse(), (req, res) -> {
        });

        assertThat(appender.list).isEmpty();
    }

    /**
     * 验证“IdentityAuthController 校验菜单权限码时输出明确 permission-check INFO 日志”场景。
     */
    @Test
    @DisplayName("IdentityAuthController 校验菜单权限码时输出明确 permission-check INFO 日志")
    void checkPermissionLogsMenuCodeAndResult() {
        ListAppender<ILoggingEvent> appender = attachAppender(IdentityAuthController.class, Level.INFO);
        IdentityUseCase useCase = mock(IdentityUseCase.class);
        when(useCase.hasPermissionCode(1L, "ADMIN", "MENU_HOME")).thenReturn(true);
        when(useCase.hasPermissionCode(1L, "ADMIN", "MENU_LOG")).thenReturn(false);

        IdentityAuthController controller = new IdentityAuthController(useCase, mock(AuthUseCase.class));
        PermissionCheckVO allowedResult = controller.checkPermission(1L, "ADMIN", "MENU_HOME");
        PermissionCheckVO deniedResult = controller.checkPermission(1L, "ADMIN", "MENU_LOG");

        assertThat(allowedResult.allowed()).isTrue();
        assertThat(deniedResult.allowed()).isFalse();
        assertThat(appender.list).hasSize(2);
        assertThat(appender.list.get(0).getLevel()).isEqualTo(Level.INFO);
        assertThat(appender.list.get(0).getFormattedMessage())
                .isEqualTo("permission-check system=ADMIN userId=1 permission=MENU_HOME allowed=true");
        assertThat(appender.list.get(1).getFormattedMessage())
                .isEqualTo("permission-check system=ADMIN userId=1 permission=MENU_LOG allowed=false");
    }

    /**
     * 为指定 Logger 临时挂载内存日志收集器。
     */
    private ListAppender<ILoggingEvent> attachAppender(Class<?> loggerClass, Level level) {
        Logger logger = (Logger) LoggerFactory.getLogger(loggerClass);
        Level previousLevel = logger.getLevel();
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.setLevel(level);
        logger.addAppender(appender);
        cleanups.add(() -> {
            logger.detachAppender(appender);
            appender.stop();
            logger.setLevel(previousLevel);
        });
        return appender;
    }
}
