package com.polyauth.infrastructure.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * HS256 JWT 编解码器。
 *
 * <p>仅使用 JDK 标准密码学 API 与 Jackson 完成签发与校验，不依赖第三方 JWT 库；
 * 令牌结构保持与标准 JWT 一致（header.payload.signature），兼容既有令牌格式。
 */
public final class JwtTokenCodec {

    private static final String ALGORITHM = "HS256";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER =
            Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<Map<String, Object>> MAP_TYPE =
            new TypeReference<>() {
            };

    private final byte[] secret;
    private final String issuer;

    public JwtTokenCodec(String secret, String issuer) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT 密钥长度至少 32 字节");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException("JWT issuer 不能为空");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.issuer = issuer;
    }

    /**
     * 签发 HS256 JWT。
     */
    public String issue(String subject, String userNo, List<String> audiences,
                        Clock clock, long expireSeconds) {
        long now = clock.instant().getEpochSecond();
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", ALGORITHM);
        header.put("typ", "JWT");
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("sub", subject);
        claims.put("userNo", userNo);
        claims.put("aud", audiences == null ? List.of() : audiences);
        claims.put("iss", issuer);
        claims.put("iat", now);
        claims.put("exp", now + expireSeconds);
        try {
            String encodedHeader = encodeJson(header);
            String encodedPayload = encodeJson(claims);
            String signingInput = encodedHeader + "." + encodedPayload;
            String signature = URL_ENCODER.encodeToString(sign(signingInput));
            return signingInput + "." + signature;
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("JWT 序列化失败", exception);
        }
    }

    /**
     * 校验签名、issuer 与过期时间后解析令牌声明。
     */
    public Claims read(String token, Clock clock) {
        if (token == null || token.isBlank()) {
            throw new TokenInvalidException("令牌为空");
        }
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            throw new TokenInvalidException("令牌格式非法");
        }
        try {
            Map<String, Object> header = MAPPER.readValue(
                    URL_DECODER.decode(parts[0]), MAP_TYPE);
            if (!ALGORITHM.equals(header.get("alg"))) {
                throw new TokenInvalidException("不支持的签名算法");
            }
            String signingInput = parts[0] + "." + parts[1];
            byte[] expected = sign(signingInput);
            byte[] actual = URL_DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expected, actual)) {
                throw new TokenInvalidException("令牌签名校验失败");
            }
            Map<String, Object> payload = MAPPER.readValue(
                    URL_DECODER.decode(parts[1]), MAP_TYPE);
            if (!issuer.equals(payload.get("iss"))) {
                throw new TokenInvalidException("令牌 issuer 不匹配");
            }
            Object expValue = payload.get("exp");
            if (!(expValue instanceof Number expNumber)) {
                throw new TokenInvalidException("令牌缺少过期时间");
            }
            Instant expiresAt = Instant.ofEpochSecond(expNumber.longValue());
            if (!expiresAt.isAfter(clock.instant())) {
                throw new TokenExpiredException();
            }
            Long issuedAtSeconds = payload.get("iat") instanceof Number number
                    ? number.longValue() : null;
            return new Claims(
                    stringValue(payload.get("sub")),
                    stringValue(payload.get("userNo")),
                    audiences(payload.get("aud")),
                    stringValue(payload.get("iss")),
                    issuedAtSeconds == null ? null : Instant.ofEpochSecond(issuedAtSeconds),
                    expiresAt);
        } catch (TokenExpiredException | TokenInvalidException exception) {
            throw exception;
        } catch (IllegalArgumentException | IOException exception) {
            throw new TokenInvalidException("令牌解析失败", exception);
        }
    }

    private String encodeJson(Map<String, Object> value) throws JsonProcessingException {
        return URL_ENCODER.encodeToString(MAPPER.writeValueAsBytes(value));
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("JWT 签名失败", exception);
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : value.toString();
    }

    private List<String> audiences(Object value) {
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>(list.size());
            for (Object item : list) {
                if (item != null) {
                    result.add(item.toString());
                }
            }
            return List.copyOf(result);
        }
        return List.of(value.toString());
    }

    /**
     * 解析后的 JWT 声明。
     */
    public record Claims(String subject, String userNo, List<String> audiences,
                         String issuer, Instant issuedAt, Instant expiresAt) {
    }

    /**
     * 令牌已过期。
     */
    public static final class TokenExpiredException extends RuntimeException {
        public TokenExpiredException() {
            super("token expired");
        }
    }

    /**
     * 令牌非法（格式、签名、issuer 等错误）。
     */
    public static final class TokenInvalidException extends RuntimeException {
        public TokenInvalidException(String message) {
            super(message);
        }

        public TokenInvalidException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
