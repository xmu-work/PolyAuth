/* 文件说明：SignatureBackfillRunner 属于基础设施实现，负责SignatureBackfillRunner相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.crypto;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * 为历史用户与关系数据补齐 HMAC 签名。
 *
 * <p>启动后一次性扫描三张表；签名缺失或与当前内容不一致时重写。
 * 通过 Spring Data JPA 的 {@link EntityManager} 读写现有策略实体对应的表，
 * 通过 {@code app.signature.backfill=false} 可关闭（测试环境默认关闭）。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.signature.backfill", havingValue = "true", matchIfMissing = true)
public class SignatureBackfillRunner implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SignatureBackfillRunner.class);

    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;
    private final RelationSignatureService signatureService;

    /**
     * 封装 run 对应的辅助计算、转换或状态操作。
     */
    @Override
    public void run(ApplicationArguments args) {
        try {
            BackfillResult result = transactionTemplate.execute(status -> {
                int users = backfillUsers();
                int grants = backfillUserRoles();
                int permissions = backfillRolePermissions();
                return new BackfillResult(users, grants, permissions);
            });
            if (result == null) {
                result = new BackfillResult(0, 0, 0);
            }
            LOGGER.info("HMAC 签名补签完成：用户 {} 条，用户-角色 {} 条，角色-权限 {} 条",
                    result.users(), result.grants(), result.rolePermissions());
        } catch (Exception exception) {
            LOGGER.warn("HMAC 签名补签跳过：{}", exception.getMessage());
        }
    }

    /**
     * 回填用户。
     */
    private int backfillUsers() {
        List<Object[]> rows = entityManager.createNativeQuery(
                "SELECT id, user_no, name_enc, phone_enc, org_id, post, "
                        + "account_status, is_deleted, signature FROM iam_user")
                .getResultList();
        int updated = 0;
        for (Object[] row : rows) {
            UserRow user = mapUser(row);
            String expected = signatureService.signUser(user.id(), user.userNo(),
                    user.nameEnc(), user.phoneEnc(), user.orgId(), user.post(),
                    user.accountStatus(), user.deleted());
            if (!expected.equals(user.signature())) {
                entityManager.createNativeQuery(
                                "UPDATE iam_user SET signature = ? WHERE id = ?")
                        .setParameter(1, expected)
                        .setParameter(2, user.id())
                        .executeUpdate();
                updated++;
            }
        }
        return updated;
    }

    /**
     * 回填用户角色。
     */
    private int backfillUserRoles() {
        List<Object[]> rows = entityManager.createNativeQuery(
                "SELECT id, user_id, role_id, status, effective_time, expire_time, "
                        + "signature FROM iam_user_role")
                .getResultList();
        int updated = 0;
        for (Object[] row : rows) {
            GrantRow grant = mapGrant(row);
            String expected = signatureService.signUserRole(
                    grant.userId(), grant.roleId(), grant.status(),
                    grant.effectiveTime(), grant.expireTime());
            if (!expected.equals(grant.signature())) {
                entityManager.createNativeQuery(
                                "UPDATE iam_user_role SET signature = ? WHERE id = ?")
                        .setParameter(1, expected)
                        .setParameter(2, grant.id())
                        .executeUpdate();
                updated++;
            }
        }
        return updated;
    }

    /**
     * 回填角色权限。
     */
    private int backfillRolePermissions() {
        List<Object[]> rows = entityManager.createNativeQuery(
                "SELECT id, role_id, permission_id, allowed_action, signature "
                        + "FROM iam_role_permission")
                .getResultList();
        int updated = 0;
        for (Object[] row : rows) {
            RolePermissionRow grant = mapRolePermission(row);
            String expected = signatureService.signRolePermission(
                    grant.roleId(), grant.permissionId(), grant.allowedAction());
            if (!expected.equals(grant.signature())) {
                entityManager.createNativeQuery(
                                "UPDATE iam_role_permission SET signature = ? WHERE id = ?")
                        .setParameter(1, expected)
                        .setParameter(2, grant.id())
                        .executeUpdate();
                updated++;
            }
        }
        return updated;
    }

    /**
     * 将查询结果映射为用户行。
     */
    private UserRow mapUser(Object[] row) {
        return new UserRow(
                numberToLong(row[0]),
                stringValue(row[1]),
                stringValue(row[2]),
                stringValue(row[3]),
                numberToLong(row[4]),
                stringValue(row[5]),
                stringValue(row[6]),
                row[7] == null ? 0 : ((Number) row[7]).intValue(),
                stringValue(row[8]));
    }

    /**
     * 将查询结果映射为授权行。
     */
    private GrantRow mapGrant(Object[] row) {
        return new GrantRow(
                numberToLong(row[0]),
                numberToLong(row[1]),
                numberToLong(row[2]),
                stringValue(row[3]),
                dateTimeValue(row[4]),
                dateTimeValue(row[5]),
                stringValue(row[6]));
    }

    /**
     * 将查询结果映射为角色权限行。
     */
    private RolePermissionRow mapRolePermission(Object[] row) {
        return new RolePermissionRow(
                numberToLong(row[0]),
                numberToLong(row[1]),
                numberToLong(row[2]),
                stringValue(row[3]),
                stringValue(row[4]));
    }

    private Long numberToLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? null : Long.valueOf(value.toString());
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    private LocalDateTime dateTimeValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof Date date) {
            return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
        }
        return LocalDateTime.parse(value.toString().replace(' ', 'T'));
    }

    private record BackfillResult(int users, int grants, int rolePermissions) {
    }

    private record UserRow(Long id, String userNo, String nameEnc, String phoneEnc,
                           Long orgId, String post, String accountStatus, int deleted,
                           String signature) {
    }

    private record GrantRow(Long id, Long userId, Long roleId, String status,
                            LocalDateTime effectiveTime, LocalDateTime expireTime,
                            String signature) {
    }

    private record RolePermissionRow(Long id, Long roleId, Long permissionId,
                                     String allowedAction, String signature) {
    }
}
