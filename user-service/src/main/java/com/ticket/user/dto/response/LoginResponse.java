package com.ticket.user.dto.response;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        Long userId,
        String username,
        String role
) {}
