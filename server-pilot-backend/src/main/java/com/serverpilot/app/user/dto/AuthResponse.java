package com.serverpilot.app.user.dto;

/**
 * Data Transfer Object for authentication responses. Contains the user
 * identity returned after successful login.
 *
 * @author karthicknathan
 * @since Dec 05, 2026
 */
public record AuthResponse(
        Long id,
        String username,
        String email,
        String message
) {
}