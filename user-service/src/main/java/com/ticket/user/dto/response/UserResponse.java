package com.ticket.user.dto.response;

import com.ticket.user.domain.User;

public record UserResponse(
        Long id,
        String username,
        String email,
        String role
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getRole().name()
        );
    }
}
