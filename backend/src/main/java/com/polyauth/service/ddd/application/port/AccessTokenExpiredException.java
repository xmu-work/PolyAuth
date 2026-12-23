/* 文件说明：声明 AccessTokenExpiredException 应用端口，以隔离业务用例与具体外部实现。 */

package com.polyauth.service.ddd.application.port;

/**
 * 访问令牌签名有效但已经过期。
 */
public class AccessTokenExpiredException extends RuntimeException {

    /**
     * 创建 AccessTokenExpiredException 实例并完成对象初始化。
     */
    public AccessTokenExpiredException() {
        super("访问令牌已过期");
    }
}
