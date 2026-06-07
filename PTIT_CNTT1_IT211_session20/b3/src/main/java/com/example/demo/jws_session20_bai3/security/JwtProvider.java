package com.example.demo.jws_session20_bai3.security;

import com.example.demo.jws_session20_bai3.entity.AppUser;
import com.example.demo.jws_session20_bai3.exception.InvalidJwtException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    public static final String ACCESS_TYPE = "ACCESS";
    public static final String REFRESH_TYPE = "REFRESH";

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final String secret;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;

    public JwtProvider(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-expiration-ms}") long accessTokenExpirationMs,
            @Value("${app.jwt.refresh-token-expiration-ms}") long refreshTokenExpirationMs
    ) {
        this.objectMapper = objectMapper;
        this.secret = secret;
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    public String createAccessToken(AppUser user, Long tokenId) {
        return createToken(user, ACCESS_TYPE, accessTokenExpirationMs, tokenId);
    }

    public String createRefreshToken(AppUser user) {
        return createToken(user, REFRESH_TYPE, refreshTokenExpirationMs, null);
    }

    public JwtClaims parseAndValidate(String token) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            throw new InvalidJwtException("Token format is invalid");
        }

        String signingInput = parts[0] + "." + parts[1];
        String expectedSignature = sign(signingInput);
        if (!MessageDigest.isEqual(
                expectedSignature.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8)
        )) {
            throw new InvalidJwtException("Token signature is invalid");
        }

        Map<String, Object> claims = decodeJson(parts[1]);
        Long expiresAtSeconds = readLongClaim(claims, "exp");
        if (expiresAtSeconds == null) {
            throw new InvalidJwtException("Token expiration is missing");
        }

        Instant expiresAt = Instant.ofEpochSecond(expiresAtSeconds);
        if (!expiresAt.isAfter(Instant.now())) {
            throw new InvalidJwtException("Token has expired");
        }

        return new JwtClaims(
                readStringClaim(claims, "sub"),
                readLongClaim(claims, "user_id"),
                readLongClaim(claims, "token_id"),
                readStringClaim(claims, "type"),
                expiresAt
        );
    }

    private String createToken(AppUser user, String type, long expirationMs, Long tokenId) {
        long issuedAtSeconds = Instant.now().getEpochSecond();
        long expiresAtSeconds = issuedAtSeconds + (expirationMs / 1000);

        Map<String, Object> header = Map.of(
                "alg", "HS256",
                "typ", "JWT"
        );
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", user.getUsername());
        payload.put("user_id", user.getId());
        payload.put("type", type);
        payload.put("jti", UUID.randomUUID().toString());
        payload.put("iat", issuedAtSeconds);
        payload.put("exp", expiresAtSeconds);
        if (tokenId != null) {
            payload.put("token_id", tokenId);
        }

        String signingInput = encodeJson(header) + "." + encodeJson(payload);
        return signingInput + "." + sign(signingInput);
    }

    private String encodeJson(Map<String, Object> content) {
        try {
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(objectMapper.writeValueAsBytes(content));
        } catch (JsonProcessingException exception) {
            throw new InvalidJwtException("Could not create token", exception);
        }
    }

    private Map<String, Object> decodeJson(String encoded) {
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(encoded);
            return objectMapper.readValue(decoded, MAP_TYPE);
        } catch (IllegalArgumentException | JsonProcessingException exception) {
            throw new InvalidJwtException("Token payload is invalid", exception);
        }
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new InvalidJwtException("Could not sign token", exception);
        }
    }

    private String readStringClaim(Map<String, Object> claims, String claimName) {
        Object value = claims.get(claimName);
        return value == null ? null : value.toString();
    }

    private Long readLongClaim(Map<String, Object> claims, String claimName) {
        Object value = claims.get(claimName);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Long.parseLong(text);
            } catch (NumberFormatException exception) {
                throw new InvalidJwtException("Token numeric claim is invalid", exception);
            }
        }
        return null;
    }
}
