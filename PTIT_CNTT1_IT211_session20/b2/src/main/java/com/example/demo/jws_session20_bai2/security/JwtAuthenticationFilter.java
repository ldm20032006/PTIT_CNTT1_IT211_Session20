package com.example.demo.jws_session20_bai2.security;

import com.example.demo.jws_session20_bai2.entity.Role;
import com.example.demo.jws_session20_bai2.entity.TokenSession;
import com.example.demo.jws_session20_bai2.repository.TokenSessionRepository;
import com.example.demo.jws_session20_bai2.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final TokenSessionRepository tokenSessionRepository;

    public JwtAuthenticationFilter(JwtService jwtService, TokenSessionRepository tokenSessionRepository) {
        this.jwtService = jwtService;
        this.tokenSessionRepository = tokenSessionRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String tokenValue = resolveBearerToken(request);

        if (StringUtils.hasText(tokenValue)) {
            try {
                authenticate(tokenValue, request);
            } catch (BadCredentialsException | JwtException | IllegalArgumentException exception) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json");
                response.getWriter().write("{\"message\":\"Unauthorized\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void authenticate(String tokenValue, HttpServletRequest request) {
        Jwt jwt = jwtService.decode(tokenValue);
        if (!jwtService.isAccessToken(jwt)) {
            throw new BadCredentialsException("Invalid access token type");
        }

        Long sessionId = jwtService.extractSessionId(jwt)
                .orElseThrow(() -> new BadCredentialsException("Missing token session"));

        TokenSession tokenSession = tokenSessionRepository.findById(sessionId)
                .filter(TokenSession::isUsable)
                .filter(session -> session.getAccount().isActive())
                .filter(session -> session.getAccount().getUsername().equals(jwt.getSubject()))
                .orElseThrow(() -> new BadCredentialsException("Token session is revoked or expired"));

        List<GrantedAuthority> authorities = tokenSession.getAccount()
                .getRoles()
                .stream()
                .map(Role::getRoleName)
                .map(roleName -> (GrantedAuthority) new SimpleGrantedAuthority(roleName))
                .toList();

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                tokenSession.getAccount().getUsername(),
                null,
                authorities
        );
        authentication.setDetails(jwt);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private String resolveBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            return authorization.substring(7);
        }
        return null;
    }
}
