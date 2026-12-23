/* 文件说明：声明 PasswordVerifier 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 密码哈希校验端口。
 */
public interface PasswordVerifier {

    /**
     * 验证目标条件并在不满足时拒绝当前操作。
     */
    boolean verify(String rawPassword, String storedHash);
}
