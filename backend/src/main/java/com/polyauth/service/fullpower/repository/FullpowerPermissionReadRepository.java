/* 文件说明：FullpowerPermissionReadRepository 负责从 R2DBC 数据源读取 Fullpower 权限查询所需的数据。 */

package com.polyauth.service.fullpower.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 高频权限查询的 R2DBC 只读仓储。
 *
 * <p>复用与 JPA 侧相同的物理表；通过递归 CTE 一次完成“用户角色 → 父角色 →
 * 角色权限 → 权限编码”的读取，避免 N+1 查询。
 */
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.fullpower.enabled", havingValue = "true")
public class FullpowerPermissionReadRepository {

    private static final String ROLE_TREE = """
            WITH RECURSIVE role_tree AS (
                SELECT role_id FROM iam_user_role
                WHERE user_id = :userId AND status = 'ACTIVE'
                UNION
                SELECT rp.parent_id FROM iam_role_parent rp
                JOIN role_tree rt ON rp.role_id = rt.role_id
            )
            """;

    private final DatabaseClient databaseClient;

    /**
     * 查询用户在目标系统内的有效权限。
     */
    public Flux<PermissionView> findPermissions(Long userId, String systemCode) {
        String sql = ROLE_TREE + """
                SELECT DISTINCT p.id AS permission_id,
                                p.permission_code,
                                p.permission_name
                FROM iam_role_permission rp
                JOIN iam_permission p ON p.id = rp.permission_id
                JOIN iam_system s ON s.id = p.system_id
                WHERE rp.role_id IN (SELECT role_id FROM role_tree)
                  AND s.system_code = :systemCode
                  AND p.is_deleted = 0
                  AND p.status = 'ACTIVE'
                ORDER BY p.permission_code
                """;
        return databaseClient.sql(sql)
                .bind("userId", userId)
                .bind("systemCode", systemCode)
                .map((row, metadata) -> new PermissionView(
                        row.get("permission_id", Long.class),
                        row.get("permission_code", String.class),
                        row.get("permission_name", String.class)))
                .all();
    }

    /**
     * 判断用户是否拥有指定权限编码。
     */
    public Mono<Boolean> hasPermission(Long userId, String systemCode, String permissionCode) {
        return findPermissions(userId, systemCode)
                .any(view -> view.permissionCode().equals(permissionCode));
    }

    /**
     * 查询用户有效角色编码。
     */
    public Flux<String> findRoleCodes(Long userId) {
        String sql = ROLE_TREE + """
                SELECT DISTINCT r.role_code
                FROM iam_role r
                JOIN role_tree rt ON r.id = rt.role_id
                WHERE r.is_deleted = 0
                  AND r.status = 'ACTIVE'
                ORDER BY r.role_code
                """;
        return databaseClient.sql(sql)
                .bind("userId", userId)
                .map((row, metadata) -> row.get("role_code", String.class))
                .all();
    }

    /**
     * 权限只读投影。
     */
    public record PermissionView(Long permissionId, String permissionCode,
                                 String permissionName) {
    }
}
