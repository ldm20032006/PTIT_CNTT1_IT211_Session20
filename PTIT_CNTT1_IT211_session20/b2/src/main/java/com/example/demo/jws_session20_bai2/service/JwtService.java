package com.example.demo.jws_session20_bai2.service;

import com.example.demo.jws_session20_bai2.entity.Account;
import com.example.demo.jws_session20_bai2.entity.Role;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.nimbusds.jose.proc.SecurityContext;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String ACCESS_TOKEN_TYPE = "ACCESS";
    private static final String REFRESH_TOKEN_TYPE = "REFRESH";
    private static final String SESSION_ID_CLAIM = "sessionId";
    private static final String TOKEN_TYPE_CLAIM = "tokenType";

    @Value("${gallery.jwt.secret}")
    private String secret;

    @Value("${gallery.jwt.access-token-minutes:15}")
    private long accessTokenMinutes;

    @Value("${gallery.jwt.refresh-token-days:7}")
    private long refreshTokenDays;

    public String generateAccessToken(Account account, Long sessionId) {
        List<String> roles = account.getRoles()
                .stream()
                .map(Role::getRoleName)
                .toList();

        return encodeToken(account, sessionId, ACCESS_TOKEN_TYPE, accessTokenDuration(), roles);
    }

    public String generateRefreshToken(Account account, Long sessionId) {
        return encodeToken(account, sessionId, REFRESH_TOKEN_TYPE, refreshTokenDuration(), List.of());
    }

    public Jwt decode(String tokenValue) {
        return jwtDecoder().decode(tokenValue);
    }

    public boolean isAccessToken(Jwt jwt) {
        return ACCESS_TOKEN_TYPE.equals(jwt.getClaimAsString(TOKEN_TYPE_CLAIM));
    }

    public boolean isRefreshToken(Jwt jwt) {
        return REFRESH_TOKEN_TYPE.equals(jwt.getClaimAsString(TOKEN_TYPE_CLAIM));
    }

    public Optional<Long> extractSessionId(Jwt jwt) {
        return Optional.ofNullable(jwt.getClaims().get(SESSION_ID_CLAIM))
                .map(String::valueOf)
                .map(Long::valueOf);
    }

    public long accessTokenSeconds() {
        return accessTokenDuration().toSeconds();
    }

    public long refreshTokenSeconds() {
        return refreshTokenDuration().toSeconds();
    }

    private String encodeToken(
            Account account,
            Long sessionId,
            String tokenType,
            Duration duration,
            List<String> roles
    ) {
        Instant now = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("gallery-api")
                .issuedAt(now)
                .expiresAt(now.plus(duration))
                .subject(account.getUsername())
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .claim(SESSION_ID_CLAIM, sessionId);

        if (!roles.isEmpty()) {
            claims.claim("roles", roles);
        }

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        JwtEncoderParameters parameters = JwtEncoderParameters.from(header, claims.build());
        return jwtEncoder().encode(parameters).getTokenValue();
    }

    private JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<SecurityContext>(secretKey()));
    }

    private JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(secretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    private SecretKey secretKey() {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private Duration accessTokenDuration() {
        return Duration.ofMinutes(accessTokenMinutes);
    }

    private Duration refreshTokenDuration() {
        return Duration.ofDays(refreshTokenDays);
    }
}
