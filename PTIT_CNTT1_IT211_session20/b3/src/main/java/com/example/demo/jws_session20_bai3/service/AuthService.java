package com.example.demo.jws_session20_bai3.service;

import com.example.demo.jws_session20_bai3.dto.AuthResponse;
import com.example.demo.jws_session20_bai3.dto.LoginRequest;
import com.example.demo.jws_session20_bai3.dto.MessageResponse;
import com.example.demo.jws_session20_bai3.dto.RefreshTokenRequest;
import com.example.demo.jws_session20_bai3.dto.RegisterRequest;
import com.example.demo.jws_session20_bai3.dto.UserResponse;
import com.example.demo.jws_session20_bai3.entity.AppUser;
import com.example.demo.jws_session20_bai3.entity.UserToken;
import com.example.demo.jws_session20_bai3.exception.DuplicateResourceException;
import com.example.demo.jws_session20_bai3.exception.InvalidJwtException;
import com.example.demo.jws_session20_bai3.repository.AppUserRepository;
import com.example.demo.jws_session20_bai3.repository.UserTokenRepository;
import com.example.demo.jws_session20_bai3.security.JwtClaims;
import com.example.demo.jws_session20_bai3.security.JwtProvider;
import java.util.List;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final UserTokenRepository userTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    public AuthService(
            AuthenticationManager authenticationManager,
            AppUserRepository userRepository,
            UserTokenRepository userTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtProvider jwtProvider
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.userTokenRepository = userTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtProvider = jwtProvider;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username already exists");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already exists");
        }

        AppUser savedUser = userRepository.save(new AppUser(
                request.username(),
                passwordEncoder.encode(request.password()),
                request.email()
        ));
        return new UserResponse(savedUser.getId(), savedUser.getUsername(), savedUser.getEmail());
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );
        AppUser user = (AppUser) authentication.getPrincipal();
        String refreshToken = jwtProvider.createRefreshToken(user);
        UserToken savedToken = userTokenRepository.saveAndFlush(UserToken.active(refreshToken, user));
        String accessToken = jwtProvider.createAccessToken(user, savedToken.getId());
        return new AuthResponse(accessToken, refreshToken);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        UserToken storedToken = userTokenRepository.findActiveByRefreshTokenWithUser(request.refreshToken())
                .orElseThrow(() -> new BadCredentialsException("Refresh token is revoked, expired, or unknown"));

        JwtClaims claims = parseRefreshClaims(request.refreshToken(), storedToken);
        if (!JwtProvider.REFRESH_TYPE.equals(claims.type())
                || !storedToken.getUser().getId().equals(claims.userId())) {
            throw new BadCredentialsException("Refresh token claims are invalid");
        }

        String accessToken = jwtProvider.createAccessToken(storedToken.getUser(), storedToken.getId());
        return new AuthResponse(accessToken, storedToken.getRefreshToken());
    }

    @Transactional
    public MessageResponse logout() {
        AppUser currentUser = currentUser();
        List<UserToken> revokedTokens = userTokenRepository
                .findByUser_IdAndRevokedFalseAndExpiredFalse(currentUser.getId())
                .stream()
                .map(UserToken::revoke)
                .toList();
        userTokenRepository.saveAll(revokedTokens);
        return new MessageResponse("Logged out successfully");
    }

    private JwtClaims parseRefreshClaims(String refreshToken, UserToken storedToken) {
        try {
            return jwtProvider.parseAndValidate(refreshToken);
        } catch (InvalidJwtException exception) {
            userTokenRepository.save(storedToken.expire());
            throw new BadCredentialsException("Refresh token has expired or is invalid");
        }
    }

    private AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUser user)) {
            throw new BadCredentialsException("User is not authenticated");
        }
        return user;
    }
}
