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

    @Override
    public IssuedToken issue(String userNo, List<String> systems) {
        String token = codec().issue(userNo, userNo, systems, clock, accessTokenExpire);
        return new IssuedToken(token, accessTokenExpire);
    }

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

    private JwtTokenCodec codec() {
        return new JwtTokenCodec(secret, issuer);
    }
}
