package com.example.demo.jws_session20_bai3.security;

import java.time.Instant;

public record JwtClaims(
        String username,
        Long userId,
        Long tokenId,
        String type,
        Instant expiresAt
) {
}
