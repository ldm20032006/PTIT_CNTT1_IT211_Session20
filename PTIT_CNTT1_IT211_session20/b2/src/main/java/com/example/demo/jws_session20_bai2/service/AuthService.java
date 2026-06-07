package com.example.demo.jws_session20_bai2.service;

import com.example.demo.jws_session20_bai2.dto.AuthResponse;
import com.example.demo.jws_session20_bai2.dto.LoginRequest;
import com.example.demo.jws_session20_bai2.dto.LogoutRequest;
import com.example.demo.jws_session20_bai2.dto.MessageResponse;
import com.example.demo.jws_session20_bai2.dto.RefreshRequest;
import com.example.demo.jws_session20_bai2.entity.Account;
import com.example.demo.jws_session20_bai2.entity.TokenSession;
import com.example.demo.jws_session20_bai2.repository.AccountRepository;
import com.example.demo.jws_session20_bai2.repository.TokenSessionRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AuthService {

    private static final String BEARER_TOKEN_TYPE = "Bearer";

    private final AuthenticationManager authenticationManager;
    private final AccountRepository accountRepository;
    private final TokenSessionRepository tokenSessionRepository;
    private final JwtService jwtService;

    public AuthService(
            AuthenticationManager authenticationManager,
            AccountRepository accountRepository,
            TokenSessionRepository tokenSessionRepository,
            JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.accountRepository = accountRepository;
        this.tokenSessionRepository = tokenSessionRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                request.username(),
                request.password()
        ));

        Account account = accountRepository.findByUsername(request.username())
                .filter(Account::isActive)
                .orElseThrow(() -> new BadCredentialsException("Invalid account"));

        TokenSession tokenSession = tokenSessionRepository.save(new TokenSession(
                UUID.randomUUID().toString(),
                false,
                false,
                account
        ));
        String refreshToken = jwtService.generateRefreshToken(account, tokenSession.getId());
        tokenSession.setRefreshTokenValue(refreshToken);
        tokenSessionRepository.save(tokenSession);

        String accessToken = jwtService.generateAccessToken(account, tokenSession.getId());
        return new AuthResponse(
                accessToken,
                refreshToken,
                BEARER_TOKEN_TYPE,
                jwtService.accessTokenSeconds(),
                jwtService.refreshTokenSeconds()
        );
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        Jwt refreshJwt = jwtService.decode(request.refreshToken());
        if (!jwtService.isRefreshToken(refreshJwt)) {
            throw new BadCredentialsException("Invalid refresh token type");
        }

        Long sessionId = jwtService.extractSessionId(refreshJwt)
                .orElseThrow(() -> new BadCredentialsException("Missing token session"));

        TokenSession tokenSession = tokenSessionRepository.findById(sessionId)
                .filter(TokenSession::isUsable)
                .filter(session -> session.getRefreshTokenValue().equals(request.refreshToken()))
                .filter(session -> session.getAccount().getUsername().equals(refreshJwt.getSubject()))
                .orElseThrow(() -> new BadCredentialsException("Refresh token is revoked or expired"));

        String accessToken = jwtService.generateAccessToken(tokenSession.getAccount(), tokenSession.getId());
        return new AuthResponse(
                accessToken,
                tokenSession.getRefreshTokenValue(),
                BEARER_TOKEN_TYPE,
                jwtService.accessTokenSeconds(),
                jwtService.refreshTokenSeconds()
        );
    }

    @Transactional
    public MessageResponse logout(LogoutRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BadCredentialsException("Authentication is required");
        }

        Account account = accountRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Invalid account"));
        Optional<Long> currentSessionId = extractCurrentSessionId(authentication);
        String refreshToken = Optional.ofNullable(request)
                .map(LogoutRequest::refreshToken)
                .orElse("");

        List<TokenSession> sessions = tokenSessionRepository.findByAccount(account);
        long revokedSessions = sessions.stream()
                .filter(session -> matchesCurrentSession(session, currentSessionId, refreshToken))
                .peek(session -> {
                    session.setRevoked(true);
                    session.setExpired(true);
                })
                .map(tokenSessionRepository::save)
                .count();

        String message = revokedSessions > 0 ? "Logout successful" : "No token session matched";
        return new MessageResponse(message);
    }

    private Optional<Long> extractCurrentSessionId(Authentication authentication) {
        if (authentication.getDetails() instanceof Jwt jwt) {
            return jwtService.extractSessionId(jwt);
        }
        return Optional.empty();
    }

    private boolean matchesCurrentSession(
            TokenSession session,
            Optional<Long> currentSessionId,
            String refreshToken
    ) {
        boolean matchesAccessTokenSession = currentSessionId
                .map(session.getId()::equals)
                .orElse(false);
        boolean matchesRefreshToken = StringUtils.hasText(refreshToken)
                && refreshToken.equals(session.getRefreshTokenValue());

        return matchesAccessTokenSession || matchesRefreshToken;
    }
}
