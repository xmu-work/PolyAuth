package com.polyauth.infrastructure.crypto;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 为历史用户与关系数据补齐 HMAC 签名。
 *
 * <p>启动后一次性扫描三张表；签名缺失或与当前内容不一致时重写。
 * 通过 {@code app.signature.backfill=false} 可关闭（测试环境默认关闭）。
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.signature.backfill", havingValue = "true", matchIfMissing = true)
public class SignatureBackfillRunner implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(SignatureBackfillRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final RelationSignatureService signatureService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int users = backfillUsers();
            int grants = backfillUserRoles();
            int permissions = backfillRolePermissions();
            LOGGER.info("HMAC 签名补签完成：用户 {} 条，用户-角色 {} 条，角色-权限 {} 条",
                    users, grants, permissions);
        } catch (Exception exception) {
            LOGGER.warn("HMAC 签名补签跳过：{}", exception.getMessage());
        }
    }

    private int backfillUsers() {
        List<UserRow> rows = jdbcTemplate.query(
                "SELECT id, user_no, name_enc, phone_enc, org_id, post, "
                        + "account_status, is_deleted, signature FROM iam_user",
                (resultSet, rowNum) -> mapUser(resultSet));
        int updated = 0;
        for (UserRow row : rows) {
            String expected = signatureService.signUser(row.id(), row.userNo(),
                    row.nameEnc(), row.phoneEnc(), row.orgId(), row.post(),
                    row.accountStatus(), row.deleted());
            if (!expected.equals(row.signature())) {
                jdbcTemplate.update("UPDATE iam_user SET signature = ? WHERE id = ?",
                        expected, row.id());
                updated++;
            }
        }
        return updated;
    }

    private int backfillUserRoles() {
        List<GrantRow> rows = jdbcTemplate.query(
                "SELECT id, user_id, role_id, status, effective_time, expire_time, "
                        + "signature FROM iam_user_role",
                (resultSet, rowNum) -> mapGrant(resultSet));
        int updated = 0;
        for (GrantRow row : rows) {
            String expected = signatureService.signUserRole(
                    row.userId(), row.roleId(), row.status(),
                    row.effectiveTime(), row.expireTime());
            if (!expected.equals(row.signature())) {
                jdbcTemplate.update("UPDATE iam_user_role SET signature = ? WHERE id = ?",
                        expected, row.id());
                updated++;
            }
        }
        return updated;
    }

    private int backfillRolePermissions() {
        List<RolePermissionRow> rows = jdbcTemplate.query(
                "SELECT id, role_id, permission_id, allowed_action, signature "
                        + "FROM iam_role_permission",
                (resultSet, rowNum) -> mapRolePermission(resultSet));
        int updated = 0;
        for (RolePermissionRow row : rows) {
            String expected = signatureService.signRolePermission(
                    row.roleId(), row.permissionId(), row.allowedAction());
            if (!expected.equals(row.signature())) {
                jdbcTemplate.update(
                        "UPDATE iam_role_permission SET signature = ? WHERE id = ?",
                        expected, row.id());
                updated++;
            }
        }
        return updated;
    }

    private UserRow mapUser(ResultSet resultSet) throws SQLException {
        return new UserRow(
                resultSet.getLong("id"),
                resultSet.getString("user_no"),
                resultSet.getString("name_enc"),
                resultSet.getString("phone_enc"),
                nullableLong(resultSet, "org_id"),
                resultSet.getString("post"),
                resultSet.getString("account_status"),
                resultSet.getInt("is_deleted"),
                resultSet.getString("signature"));
    }

    private GrantRow mapGrant(ResultSet resultSet) throws SQLException {
        return new GrantRow(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getLong("role_id"),
                resultSet.getString("status"),
                nullableDateTime(resultSet, "effective_time"),
                nullableDateTime(resultSet, "expire_time"),
                resultSet.getString("signature"));
    }

    private RolePermissionRow mapRolePermission(ResultSet resultSet) throws SQLException {
        return new RolePermissionRow(
                resultSet.getLong("id"),
                resultSet.getLong("role_id"),
                resultSet.getLong("permission_id"),
                resultSet.getString("allowed_action"),
                resultSet.getString("signature"));
    }

    private Long nullableLong(ResultSet resultSet, String column) throws SQLException {
        long value = resultSet.getLong(column);
        return resultSet.wasNull() ? null : value;
    }

    private LocalDateTime nullableDateTime(ResultSet resultSet, String column)
            throws SQLException {
        Timestamp value = resultSet.getTimestamp(column);
        return value == null ? null : value.toLocalDateTime();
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
