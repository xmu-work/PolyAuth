/* 文件说明：声明 AccessTokenInvalidException 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 访问令牌签名、签发方或结构无效。
 */
public class AccessTokenInvalidException extends RuntimeException {

    /**
     * 创建 AccessTokenInvalidException 实例并完成对象初始化。
     */
    public AccessTokenInvalidException(Throwable cause) {
        super("访问令牌无效", cause);
    }
}
