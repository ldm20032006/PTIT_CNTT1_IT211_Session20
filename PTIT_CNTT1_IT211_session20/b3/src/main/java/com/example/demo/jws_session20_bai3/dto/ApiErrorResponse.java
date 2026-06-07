package com.example.demo.jws_session20_bai3.dto;

public record ApiErrorResponse(
        int status,
        String error,
        String message
) {
}
