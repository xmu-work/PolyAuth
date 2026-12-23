/* 文件说明：声明 AccountCrypto 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 账号敏感字段加解密、密码哈希、检索哈希和展示脱敏端口。
 */
public interface AccountCrypto {

    /**
     * 加密并返回处理结果。
     */
    String encrypt(String plaintext);

    /**
     * 解密并返回处理结果。
     */
    String decrypt(String encrypted);

    /**
     * 计算哈希并返回处理结果。
     */
    String hash(String value);

    /**
     * 封装 hmac 对应的辅助计算、转换或状态操作。
     */
    String hmac(String secret, String value);

    /**
     * 计算哈希密码。
     */
    String hashPassword(String password);

    /**
     * 脱敏名称。
     */
    String maskName(String name);

    /**
     * 脱敏电话。
     */
    String maskPhone(String phone);
}
