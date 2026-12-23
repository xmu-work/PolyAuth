/* 文件说明：自动化测试：验证 FullpowerPermissionHandler 的响应行为与边界约束。 */

package com.polyauth.service.fullpower.functional;

import com.polyauth.service.fullpower.repository.FullpowerPermissionReadRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 满血模型 WebFlux 高频权限接口测试：覆盖正常查询与非法参数边界。
 */
class FullpowerPermissionHandlerTest {

    private final FullpowerPermissionReadRepository readRepository =
            mock(FullpowerPermissionReadRepository.class);
    private final FullpowerPermissionHandler handler =
            new FullpowerPermissionHandler(readRepository);
    private final WebTestClient client = WebTestClient.bindToRouterFunction(
            new FullpowerPermissionRoutes().highFrequencyPermissionRoutes(handler)).build();

    /**
     * 验证权限列表接口返回用户在前端权限树中的权限编码。
     */
    @Test
    @DisplayName("R15 WebFlux 权限列表接口返回 R2DBC 查询结果")
    void permissionsReturnsRepositoryItems() {
        when(readRepository.findPermissions(7L, "ADMIN"))
                .thenReturn(Flux.just(new FullpowerPermissionReadRepository.PermissionView(
                        10004L, "MENU_ROLE", "角色管理")));

        client.get()
                .uri("/reactive/permissions?userId=7&systemCode=ADMIN")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.userId").isEqualTo(7)
                .jsonPath("$.permissions[0].permissionCode").isEqualTo("MENU_ROLE");
    }

    /**
     * 验证权限判定接口对缺失或非法 userId 返回 400。
     */
    @Test
    @DisplayName("R15 WebFlux 高频接口拒绝非法参数")
    void rejectsInvalidParameters() {
        client.get()
                .uri("/reactive/permissions/check?userId=0&permissionCode=MENU_ROLE")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("userId 与 permissionCode 不能为空");
    }

    /**
     * 验证角色编码接口返回有效角色列表。
     */
    @Test
    @DisplayName("R15 WebFlux 角色编码接口返回用户有效角色")
    void roleCodesReturnsRoles() {
        when(readRepository.findRoleCodes(7L)).thenReturn(Flux.just("EMPLOYEE"));

        client.get()
                .uri("/reactive/users/7/roles")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.roles[0]").isEqualTo("EMPLOYEE");
    }
}
