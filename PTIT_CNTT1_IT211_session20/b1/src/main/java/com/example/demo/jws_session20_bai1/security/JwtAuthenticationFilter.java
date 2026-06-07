package com.example.demo.jws_session20_bai1.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.demo.jws_session20_bai1.entity.Employee;
import com.example.demo.jws_session20_bai1.repository.EmployeeRepository;
import com.example.demo.jws_session20_bai1.repository.TokenRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final EmployeeRepository employeeRepository;
    private final TokenRepository tokenRepository;

    public JwtAuthenticationFilter(
        JwtService jwtService,
        EmployeeRepository employeeRepository,
        TokenRepository tokenRepository
    ) {
        this.jwtService = jwtService;
        this.employeeRepository = employeeRepository;
        this.tokenRepository = tokenRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return List.of("/api/auth/login", "/api/auth/refresh").stream()
            .anyMatch(publicPath -> publicPath.equals(request.getServletPath()));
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

        String rawToken = authHeader.substring(BEARER_PREFIX.length());
        try {
            String username = jwtService.extractUsername(rawToken);
            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                Employee employee = employeeRepository.findByUsername(username)
                    .orElseThrow(() -> new JwtValidationException("Employee not found"));

                boolean databaseTokenValid = tokenRepository.findByTokenValueAndTokenType(rawToken, TokenType.ACCESS)
                    .filter(token -> !token.isRevoked() && !token.isExpired())
                    .isPresent();

                if (!databaseTokenValid || !jwtService.isTokenValid(rawToken, employee, TokenType.ACCESS)) {
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
                    return;
                }

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    employee,
                    null,
                    employee.getAuthorities()
                );
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

            filterChain.doFilter(request, response);
        } catch (JwtValidationException | IllegalArgumentException exception) {
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
        }
    }
}
