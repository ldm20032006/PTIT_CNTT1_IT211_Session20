package com.example.demo.jws_session20_bai3.controller;

import com.example.demo.jws_session20_bai3.dto.AuthResponse;
import com.example.demo.jws_session20_bai3.dto.LoginRequest;
import com.example.demo.jws_session20_bai3.dto.MessageResponse;
import com.example.demo.jws_session20_bai3.dto.RefreshTokenRequest;
import com.example.demo.jws_session20_bai3.dto.RegisterRequest;
import com.example.demo.jws_session20_bai3.dto.UserResponse;
import com.example.demo.jws_session20_bai3.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/logout")
    public MessageResponse logout() {
        return authService.logout();
    }
}
