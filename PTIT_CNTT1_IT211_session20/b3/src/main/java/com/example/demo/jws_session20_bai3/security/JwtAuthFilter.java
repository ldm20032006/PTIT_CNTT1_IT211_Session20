package com.example.demo.jws_session20_bai3.security;

import com.example.demo.jws_session20_bai3.dto.ApiErrorResponse;
import com.example.demo.jws_session20_bai3.entity.AppUser;
import com.example.demo.jws_session20_bai3.entity.UserToken;
import com.example.demo.jws_session20_bai3.exception.InvalidJwtException;
import com.example.demo.jws_session20_bai3.repository.UserTokenRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Set<String> PUBLIC_POST_PATHS = Set.of(
            "/api/inventory/auth/register",
            "/api/inventory/auth/login",
            "/api/inventory/auth/refresh"
    );

    private final JwtProvider jwtProvider;
    private final UserTokenRepository userTokenRepository;
    private final ObjectMapper objectMapper;

    public JwtAuthFilter(
            JwtProvider jwtProvider,
            UserTokenRepository userTokenRepository,
            ObjectMapper objectMapper
    ) {
        this.jwtProvider = jwtProvider;
        this.userTokenRepository = userTokenRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "POST".equals(request.getMethod()) && PUBLIC_POST_PATHS.contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            authenticateWithAccessToken(authHeader.substring(BEARER_PREFIX.length()), request);
            filterChain.doFilter(request, response);
        } catch (InvalidJwtException exception) {
            SecurityContextHolder.clearContext();
            writeUnauthorized(response, exception.getMessage());
        }
    }

    private void authenticateWithAccessToken(String accessToken, HttpServletRequest request) {
        JwtClaims claims = jwtProvider.parseAndValidate(accessToken);
        if (!JwtProvider.ACCESS_TYPE.equals(claims.type()) || claims.tokenId() == null || claims.userId() == null) {
            throw new InvalidJwtException("Access token claims are invalid");
        }

        UserToken sessionToken = userTokenRepository
                .findActiveByIdAndUserIdWithUser(claims.tokenId(), claims.userId())
                .filter(UserToken::isActive)
                .orElseThrow(() -> new InvalidJwtException("Session token is revoked or expired"));
        AppUser user = sessionToken.getUser();

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                user,
                null,
                user.getAuthorities()
        );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(
                response.getOutputStream(),
                new ApiErrorResponse(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized", message)
        );
    }
}
