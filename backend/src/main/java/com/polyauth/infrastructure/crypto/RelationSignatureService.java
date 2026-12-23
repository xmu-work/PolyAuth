/* 文件说明：RelationSignatureService 属于基础设施实现，负责RelationSignature相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.crypto;

import com.polyauth.service.functional.signature.SignatureSpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

/**
 * 用户信息、用户-角色关系、角色-权限关系的 HMAC-SHA256 完整性签名。
 *
 * <p>签名规范集中在 {@link SignatureSpec} 纯函数中；本组件只负责以全局
 * {@code crypto.hmac-key} 计算和常量时间比对，不持有任何业务状态。
 */
@Component
@RequiredArgsConstructor
public class RelationSignatureService {

    private final CryptoComponent cryptoComponent;

    /**
     * 计算用户信息签名。
     */
    public String signUser(Long id, String userNo, String nameEnc, String phoneEnc,
                           Long orgId, String post, String accountStatus, int deleted) {
        return cryptoComponent.hash(SignatureSpec.user(
                id, userNo, nameEnc, phoneEnc, orgId, post, accountStatus, deleted));
    }

    /**
     * 校验用户信息签名；空签名视为历史数据，交由补签任务处理。
     */
    public boolean verifyUser(String stored, Long id, String userNo, String nameEnc,
                              String phoneEnc, Long orgId, String post,
                              String accountStatus, int deleted) {
        if (stored == null || stored.isBlank()) {
            return true;
        }
        return constantTimeEquals(stored, signUser(
                id, userNo, nameEnc, phoneEnc, orgId, post, accountStatus, deleted));
    }

    /**
     * 计算用户-角色关系签名。
     */
    public String signUserRole(Long userId, Long roleId, String status,
                               LocalDateTime effectiveTime, LocalDateTime expireTime) {
        return cryptoComponent.hash(SignatureSpec.userRole(
                userId, roleId, status, effectiveTime, expireTime));
    }

    /**
     * 校验用户-角色关系签名。
     */
    public boolean verifyUserRole(String stored, Long userId, Long roleId, String status,
                                  LocalDateTime effectiveTime, LocalDateTime expireTime) {
        if (stored == null || stored.isBlank()) {
            return true;
        }
        return constantTimeEquals(stored, signUserRole(
                userId, roleId, status, effectiveTime, expireTime));
    }

    /**
     * 计算角色-权限关系签名。
     */
    public String signRolePermission(Long roleId, Long permissionId, String allowedAction) {
        return cryptoComponent.hash(
                SignatureSpec.rolePermission(roleId, permissionId, allowedAction));
    }

    /**
     * 校验角色-权限关系签名。
     */
    public boolean verifyRolePermission(String stored, Long roleId, Long permissionId,
                                        String allowedAction) {
        if (stored == null || stored.isBlank()) {
            return true;
        }
        return constantTimeEquals(stored,
                signRolePermission(roleId, permissionId, allowedAction));
    }

    /**
     * 以常量时间比较两个签名值，降低时序侧信道风险。
     */
    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8));
    }
}
