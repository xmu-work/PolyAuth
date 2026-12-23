/* 文件说明：声明 NameCipher 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 姓名密文读取端口。
 */
public interface NameCipher {

    /**
     * 解密并返回处理结果。
     */
    String decrypt(String encrypted);
}
