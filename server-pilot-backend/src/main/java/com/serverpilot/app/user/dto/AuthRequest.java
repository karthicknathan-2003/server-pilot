package com.serverpilot.app.user.dto;

/**
 * Data Transfer Object for authentication requests.
 * Used for both user registration and login operations.
 *
 * @author karthicknathan
 * @since Dec 05, 2026
 */
public record AuthRequest(
        String username,
        String password,
        String email
) {
}