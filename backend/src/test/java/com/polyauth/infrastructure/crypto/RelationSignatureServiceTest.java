/* 文件说明：自动化测试：验证RelationSignatureService相关行为与边界约束。 */

package com.polyauth.infrastructure.crypto;

import com.polyauth.TestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HMAC 关系签名测试：用户信息、用户-角色、角色-权限。
 */
class RelationSignatureServiceTest {

    private final CryptoComponent crypto = TestFixtures.crypto();
    private final RelationSignatureService signatureService =
            new RelationSignatureService(crypto);
    private final LocalDateTime effective = LocalDateTime.of(2026, 11, 22, 10, 0);
    private final LocalDateTime expire = LocalDateTime.of(2027, 11, 22, 10, 0);

    /**
     * 验证“用户信息签名可验证，任一字段被篡改即失败”场景。
     */
    @Test
    @DisplayName("用户信息签名可验证，任一字段被篡改即失败")
    void userSignatureDetectsTampering() {
        String signature = signatureService.signUser(
                1L, "admin", "name-enc", "phone-enc", 2L, "CTO", "NORMAL", 0);

        assertThat(signatureService.verifyUser(signature, 1L, "admin",
                "name-enc", "phone-enc", 2L, "CTO", "NORMAL", 0)).isTrue();
        assertThat(signatureService.verifyUser(signature, 1L, "admin",
                "tampered", "phone-enc", 2L, "CTO", "NORMAL", 0)).isFalse();
        assertThat(signatureService.verifyUser(signature, 1L, "admin",
                "name-enc", "phone-enc", 2L, "CEO", "NORMAL", 0)).isFalse();
    }

    /**
     * 验证“用户-角色关系签名可验证，状态或有效期被篡改即失败”场景。
     */
    @Test
    @DisplayName("用户-角色关系签名可验证，状态或有效期被篡改即失败")
    void userRoleSignatureDetectsTampering() {
        String signature = signatureService.signUserRole(
                1L, 2L, "ACTIVE", effective, expire);

        assertThat(signatureService.verifyUserRole(signature,
                1L, 2L, "ACTIVE", effective, expire)).isTrue();
        assertThat(signatureService.verifyUserRole(signature,
                1L, 2L, "REVOKED", effective, expire)).isFalse();
        assertThat(signatureService.verifyUserRole(signature,
                1L, 2L, "ACTIVE", effective, expire.plusDays(1))).isFalse();
    }

    /**
     * 验证“用户-角色关系签名忽略纳秒，与 DATETIME 秒级精度一致”场景。
     */
    @Test
    @DisplayName("用户-角色关系签名忽略纳秒，与 DATETIME 秒级精度一致")
    void userRoleSignatureIgnoresNanoseconds() {
        String signature = signatureService.signUserRole(
                1L, 2L, "ACTIVE",
                effective.plusNanos(123_456_789), expire.plusNanos(987_654_321));

        assertThat(signatureService.verifyUserRole(signature,
                1L, 2L, "ACTIVE", effective, expire)).isTrue();
    }

    /**
     * 验证“角色-权限关系签名可验证，操作被篡改即失败”场景。
     */
    @Test
    @DisplayName("角色-权限关系签名可验证，操作被篡改即失败")
    void rolePermissionSignatureDetectsTampering() {
        String signature = signatureService.signRolePermission(2L, 10L, "VIEW");

        assertThat(signatureService.verifyRolePermission(signature,
                2L, 10L, "VIEW")).isTrue();
        assertThat(signatureService.verifyRolePermission(signature,
                2L, 10L, "ALL")).isFalse();
    }

    /**
     * 验证“历史空签名视为未签名，由补签任务处理”场景。
     */
    @Test
    @DisplayName("历史空签名视为未签名，由补签任务处理")
    void blankSignatureIsTreatedAsLegacy() {
        assertThat(signatureService.verifyUser(null, 1L, "admin",
                "name", "phone", 1L, null, "NORMAL", 0)).isTrue();
        assertThat(signatureService.verifyUserRole("", 1L, 2L,
                "ACTIVE", null, null)).isTrue();
        assertThat(signatureService.verifyRolePermission(" ", 1L, 2L,
                "VIEW")).isTrue();
    }
}
