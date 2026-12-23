/* 文件说明：JwtAccessTokenIssuer 属于基础设施实现，负责JwtAccessTokenIssuer相关能力并隔离外部技术细节。 */

package com.polyauth.infrastructure.security;

import com.polyauth.service.ddd.application.port.AccessTokenExpiredException;
import com.polyauth.service.ddd.application.port.AccessTokenInvalidException;
import com.polyauth.service.ddd.application.port.AccessTokenIssuer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * OOP 后端独立 JWT 签发与校验实现。
 */
@Component
public class JwtAccessTokenIssuer implements AccessTokenIssuer {

    private final Clock clock;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expire:7200}")
    private long accessTokenExpire;

    @Value("${jwt.issuer:polyauth}")
    private String issuer;

    /**
     * 注入统一时钟，便于令牌测试和过期判断。
     */
    public JwtAccessTokenIssuer(Clock clock) {
        this.clock = clock;
    }

    /**
     * 签发并返回处理结果。
     */
    @Override
    public IssuedToken issue(String userNo, List<String> systems) {
        String token = codec().issue(userNo, userNo, systems, clock, accessTokenExpire);
        return new IssuedToken(token, accessTokenExpire);
    }

    /**
     * 读取目标数据并返回给调用方。
     */
    @Override
    public AccessTokenClaims read(String token) {
        try {
            JwtTokenCodec.Claims claims = codec().read(token, clock);
            return new AccessTokenClaims(claims.subject(), claims.audiences());
        } catch (JwtTokenCodec.TokenExpiredException exception) {
            throw new AccessTokenExpiredException();
        } catch (JwtTokenCodec.TokenInvalidException exception) {
            throw new AccessTokenInvalidException(exception);
        }
    }

    /**
     * 按当前密钥与签发方创建 JWT 编解码器。
     */
    private JwtTokenCodec codec() {
        return new JwtTokenCodec(secret, issuer);
    }
}
