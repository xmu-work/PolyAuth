/* 文件说明：自动化测试：验证StructuredApiSmoke相关行为与边界约束。 */

package com.polyauth.api.shared.structured;

import com.polyauth.infrastructure.persistence.structured.entity.IamApi;
import com.polyauth.infrastructure.persistence.structured.entity.IamOrg;
import com.polyauth.infrastructure.persistence.structured.entity.IamPermission;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamSystem;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.service.structured.account.AccountService;
import com.polyauth.service.structured.api.ApiService;
import com.polyauth.service.structured.organization.OrganizationService;
import com.polyauth.service.structured.permission.PermissionService;
import com.polyauth.service.structured.role.RoleService;
import com.polyauth.service.structured.system.SystemService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 结构化策略的真实 HTTP → Controller → Service → JPA → H2 全链路冒烟测试。
 *
 * <p>与 DDD 版本的 {@code OopApiSmokeTest} 对齐：使用真实结构化 Service 写入数据，
 * 再通过随机端口发起 HTTP 请求，验证登录、默认拒绝和权限判定链路。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.backend-strategy=structured",
                "spring.datasource.type=com.zaxxer.hikari.HikariDataSource",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.url=jdbc:h2:mem:structured_smoke;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
                "iam.redis.fail-open=true"
        })
class StructuredApiSmokeTest {

    private static final String LOGIN_URL = "/auth/login";
    private static final String USERS_URL = "/users";

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private SystemService systems;

    @Autowired
    private PermissionService permissions;

    @Autowired
    private ApiService apis;

    @Autowired
    private RoleService roles;

    @Autowired
    private AccountService accounts;

    @Autowired
    private OrganizationService organizations;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TransactionTemplate transactionTemplate;

    private Long seededUserId;
    private String token;

    /**
     * 封装 seedThroughStructuredServices 对应的辅助计算、转换或状态操作。
     */
    @BeforeEach
    void seedThroughStructuredServices() {
        clearDatabase();
        IamSystem system = systems.registerSystem("ADMIN", "权限后台", "结构化冒烟测试");
        IamPermission permission = permissions.createPermission(
                system.getId(), null, "USER_QUERY", "查询用户", "BUTTON", null, "VIEW", 1);
        IamApi api = apis.registerApi(
                system.getId(), "USER_QUERY_API", "查询用户列表", USERS_URL, "GET");
        permissions.bindApi(permission.getId(), api.getId());

        IamOrg organization = organizations.createOrg(
                "HQ", "总公司", "HQ", 1, null, 1);

        IamRole role = roles.createRole("SMOKE_ADMIN", "烟测管理员", "FUNC", "集成测试角色");
        roles.bindRolePermissions(role.getId(), List.of(permission.getId()), "VIEW", null);

        IamUser user = accounts.createUser(
                "smoke", "Smoke@123", "烟测用户", null, organization.getId(), null);
        roles.grantRole(user.getId(), role.getId(), null, null, "集成测试授权");
        seededUserId = user.getId();

        ResponseEntity<Map> login = rest.postForEntity(
                LOGIN_URL,
                Map.of("username", "smoke", "password", "Smoke@123",
                        "systems", List.of("ADMIN")),
                Map.class);
        assertThat(login.getStatusCode().value()).isEqualTo(200);
        token = String.valueOf(login.getBody().get("accessToken"));
    }

    /**
     * 验证“结构化策略：登录后已登记的 GET 接口可穿透到数据库”场景。
     */
    @Test
    @DisplayName("结构化策略：登录后已登记的 GET 接口可穿透到数据库")
    void registeredReadEndpointReachesDatabase() {
        ResponseEntity<Map> response = rest.exchange(
                USERS_URL + "?page=1&size=10", HttpMethod.GET, authorized(), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(200);
        assertThat(response.getBody().get("code")).isEqualTo(0);
        Map<?, ?> data = (Map<?, ?>) response.getBody().get("data");
        List<?> items = (List<?>) data.get("list");
        assertThat(items)
                .anySatisfy(item -> assertThat(
                                ((Number) ((Map<?, ?>) item).get("id")).longValue())
                        .isEqualTo(seededUserId));
    }

    /**
     * 验证“结构化策略：未登记的同路径写方法按默认拒绝返回 403/2007”场景。
     */
    @Test
    @DisplayName("结构化策略：未登记的同路径写方法按默认拒绝返回 403/2007")
    void unregisteredWriteMethodIsDenied() {
        ResponseEntity<Map> response = rest.exchange(
                USERS_URL, HttpMethod.POST, authorizedJson(Map.of()), Map.class);

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        assertThat(response.getBody().get("code")).isEqualTo(2007);
    }

    /**
     * 每个用例都从空库开始，避免唯一键与登录态互相污染。
     */
    private void clearDatabase() {
        transactionTemplate.executeWithoutResult(status -> {
            entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY FALSE")
                    .executeUpdate();
            for (String table : List.of(
                    "iam_log", "iam_token", "iam_user_role", "iam_role_permission",
                    "iam_role_parent", "iam_role_exclusion", "iam_api", "iam_permission",
                    "iam_user", "iam_org", "iam_role", "iam_system")) {
                entityManager.createNativeQuery("TRUNCATE TABLE " + table).executeUpdate();
            }
            entityManager.createNativeQuery("SET REFERENTIAL_INTEGRITY TRUE")
                    .executeUpdate();
        });
    }

    /**
     * 封装与已授权相关的辅助处理能力。
     */
    private HttpEntity<Void> authorized() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return new HttpEntity<>(headers);
    }

    /**
     * 封装 authorizedJson 对应的辅助计算、转换或状态操作。
     */
    private HttpEntity<Map<String, Object>> authorizedJson(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return new HttpEntity<>(body, headers);
    }
}
