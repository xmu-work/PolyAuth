/* 文件说明：自动化测试：验证TestFixtures相关行为与边界约束。 */

package com.polyauth;

import com.polyauth.infrastructure.crypto.CryptoComponent;
import com.polyauth.infrastructure.persistence.structured.entity.IamRole;
import com.polyauth.infrastructure.persistence.structured.entity.IamUser;
import com.polyauth.infrastructure.persistence.structured.entity.IamUserRole;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * 测试公共数据：真实的加解密组件与常用实体。
 */
public final class TestFixtures {

    /**
     * 创建 TestFixtures 实例并完成对象初始化。
     */
    private TestFixtures() {
    }

    /**
     * 创建使用测试密钥的加密组件，供业务测试加解密和校验密码。
     */
    public static CryptoComponent crypto() {
        CryptoComponent crypto = new CryptoComponent();
        ReflectionTestUtils.setField(crypto, "aesKey", "test-aes-key");
        ReflectionTestUtils.setField(crypto, "hmacKey", "test-hmac-key");
        return crypto;
    }

    /**
     * 构造包含加密姓名、密码哈希和组织信息的测试用户。
     */
    public static IamUser user(Long id, String status, CryptoComponent crypto, String password) {
        IamUser user = new IamUser();
        user.setId(id);
        user.setUserNo("u" + id);
        user.setPasswordHash(crypto.hashPassword(password));
        user.setNameEnc(crypto.encrypt("张三"));
        user.setOrgId(1L);
        user.setAccountStatus(status);
        user.setIsDeleted(0);
        return user;
    }

    /**
     * 构造指定角色编码、类型和状态的测试角色。
     */
    public static IamRole role(Long id, String status) {
        IamRole role = new IamRole();
        role.setId(id);
        role.setRoleCode("R" + id);
        role.setRoleType("FUNC");
        role.setStatus(status);
        role.setIsDeleted(0);
        return role;
    }

    /**
     * 构造包含用户、角色和状态的授权测试夹具。
     */
    public static IamUserRole grant(Long userId, Long roleId, String status) {
        IamUserRole grant = new IamUserRole();
        grant.setUserId(userId);
        grant.setRoleId(roleId);
        grant.setStatus(status);
        return grant;
    }
}
