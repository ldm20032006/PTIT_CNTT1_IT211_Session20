package com.example.demo.jws_session20_bai1.dto;

public record AuthResponse(
    String accessToken,
    String refreshToken
) {
}
