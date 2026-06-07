package com.example.demo.jws_session20_bai1.service;

import java.util.List;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.jws_session20_bai1.dto.AccessTokenResponse;
import com.example.demo.jws_session20_bai1.dto.AuthRequest;
import com.example.demo.jws_session20_bai1.dto.AuthResponse;
import com.example.demo.jws_session20_bai1.entity.Employee;
import com.example.demo.jws_session20_bai1.entity.Token;
import com.example.demo.jws_session20_bai1.exception.InvalidTokenException;
import com.example.demo.jws_session20_bai1.repository.EmployeeRepository;
import com.example.demo.jws_session20_bai1.repository.TokenRepository;
import com.example.demo.jws_session20_bai1.security.JwtService;
import com.example.demo.jws_session20_bai1.security.TokenType;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final EmployeeRepository employeeRepository;
    private final TokenRepository tokenRepository;
    private final JwtService jwtService;

    public AuthService(
        AuthenticationManager authenticationManager,
        EmployeeRepository employeeRepository,
        TokenRepository tokenRepository,
        JwtService jwtService
    ) {
        this.authenticationManager = authenticationManager;
        this.employeeRepository = employeeRepository;
        this.tokenRepository = tokenRepository;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
            request.username(),
            request.password()
        ));

        Employee employee = employeeRepository.findByUsername(request.username())
            .orElseThrow(() -> new InvalidTokenException("Employee not found"));
        String accessToken = jwtService.generateAccessToken(employee);
        String refreshToken = jwtService.generateRefreshToken(employee);

        tokenRepository.save(new Token(accessToken, TokenType.ACCESS, false, false, employee));
        tokenRepository.save(new Token(refreshToken, TokenType.REFRESH, false, false, employee));

        return new AuthResponse(accessToken, refreshToken);
    }

    @Transactional
    public AccessTokenResponse refresh(String refreshToken) {
        Token storedToken = tokenRepository.findByTokenValueAndTokenType(refreshToken, TokenType.REFRESH)
            .filter(token -> !token.isRevoked() && !token.isExpired())
            .orElseThrow(() -> new InvalidTokenException("Refresh token is revoked, expired, or missing"));

        Employee employee = storedToken.getEmployee();
        if (!jwtService.isTokenValid(refreshToken, employee, TokenType.REFRESH)) {
            storedToken.markRevokedAndExpired();
            tokenRepository.save(storedToken);
            throw new InvalidTokenException("Refresh token is invalid");
        }

        String newAccessToken = jwtService.generateAccessToken(employee);
        tokenRepository.save(new Token(newAccessToken, TokenType.ACCESS, false, false, employee));
        return new AccessTokenResponse(newAccessToken);
    }

    @Transactional
    public void logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Employee employee)) {
            throw new InvalidTokenException("No authenticated employee found");
        }

        List<Token> revokedTokens = tokenRepository.findAllByEmployeeAndRevokedFalseAndExpiredFalse(employee).stream()
            .map(Token::markRevokedAndExpired)
            .toList();
        tokenRepository.saveAll(revokedTokens);
        SecurityContextHolder.clearContext();
    }
}
