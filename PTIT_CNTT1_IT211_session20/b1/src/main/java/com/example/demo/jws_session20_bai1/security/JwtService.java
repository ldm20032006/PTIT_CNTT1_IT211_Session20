package com.example.demo.jws_session20_bai1.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.demo.jws_session20_bai1.entity.Employee;
import com.example.demo.jws_session20_bai1.entity.Role;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class JwtService {

    private static final Pattern JWT_PART_DELIMITER = Pattern.compile("\\.");
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final ObjectMapper objectMapper;
    private final String secret;
    private final long accessTokenExpirationMinutes;
    private final long refreshTokenExpirationDays;

    public JwtService(
        ObjectMapper objectMapper,
        @Value("${application.security.jwt.secret}") String secret,
        @Value("${application.security.jwt.access-token-expiration-minutes}") long accessTokenExpirationMinutes,
        @Value("${application.security.jwt.refresh-token-expiration-days}") long refreshTokenExpirationDays
    ) {
        this.objectMapper = objectMapper;
        this.secret = secret;
        this.accessTokenExpirationMinutes = accessTokenExpirationMinutes;
        this.refreshTokenExpirationDays = refreshTokenExpirationDays;
    }

    public String generateAccessToken(Employee employee) {
        return generateToken(employee, TokenType.ACCESS, Instant.now().plusSeconds(accessTokenExpirationMinutes * 60));
    }

    public String generateRefreshToken(Employee employee) {
        return generateToken(employee, TokenType.REFRESH, Instant.now().plusSeconds(refreshTokenExpirationDays * 24 * 60 * 60));
    }

    public String extractUsername(String token) {
        return String.valueOf(parseClaims(token).get("sub"));
    }

    public boolean isTokenValid(String token, Employee employee, TokenType expectedType) {
        Map<String, Object> claims = parseClaims(token);
        String username = String.valueOf(claims.get("sub"));
        TokenType tokenType = TokenType.valueOf(String.valueOf(claims.get("token_type")));
        Instant expiresAt = Instant.ofEpochSecond(((Number) claims.get("exp")).longValue());

        return employee.getUsername().equals(username)
            && expectedType == tokenType
            && expiresAt.isAfter(Instant.now());
    }

    private String generateToken(Employee employee, TokenType tokenType, Instant expiresAt) {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", employee.getUsername());
        payload.put("jti", UUID.randomUUID().toString());
        payload.put("token_type", tokenType.name());
        payload.put("iat", Instant.now().getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());
        payload.put("roles", employee.getRoles().stream()
            .map(Role::getName)
            .toList());

        String unsignedToken = encodeJson(header) + "." + encodeJson(payload);
        return unsignedToken + "." + sign(unsignedToken);
    }

    private Map<String, Object> parseClaims(String token) {
        List<String> parts = JWT_PART_DELIMITER.splitAsStream(token).toList();
        if (parts.size() != 3) {
            throw new JwtValidationException("JWT must contain header, payload, and signature");
        }

        String unsignedToken = parts.stream()
            .limit(2)
            .reduce((left, right) -> left + "." + right)
            .orElseThrow(() -> new JwtValidationException("JWT payload is missing"));

        String actualSignature = parts.get(2);
        String expectedSignature = sign(unsignedToken);
        if (!MessageDigest.isEqual(
            expectedSignature.getBytes(StandardCharsets.UTF_8),
            actualSignature.getBytes(StandardCharsets.UTF_8)
        )) {
            throw new JwtValidationException("JWT signature is invalid");
        }

        try {
            String payload = new String(Base64.getUrlDecoder().decode(parts.get(1)), StandardCharsets.UTF_8);
            return objectMapper.readValue(payload, new TypeReference<Map<String, Object>>() {
            });
        } catch (IllegalArgumentException | JacksonException exception) {
            throw new JwtValidationException("JWT payload cannot be decoded", exception);
        }
    }

    private String encodeJson(Map<String, Object> values) {
        try {
            return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(objectMapper.writeValueAsString(values).getBytes(StandardCharsets.UTF_8));
        } catch (JacksonException exception) {
            throw new JwtValidationException("JWT claims cannot be encoded", exception);
        }
    }

    private String sign(String unsignedToken) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(mac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new JwtValidationException("JWT signature cannot be created", exception);
        }
    }
}
