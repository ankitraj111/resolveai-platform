package com.resolveai.auth;

import com.resolveai.common.Enums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Request and response DTOs for authentication endpoints, aligned with frontend auth types.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Organization name is required")
            @Size(max = 255, message = "Organization name must not exceed 255 characters")
            String organizationName,

            @NotBlank(message = "Full name is required")
            @Size(max = 255, message = "Full name must not exceed 255 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
            String password
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record AuthUserResponse(
            UUID userId,
            UUID organizationId,
            String email,
            String fullName,
            String organizationName,
            Enums.Role role
    ) {
    }

    public record AuthResponse(
            String accessToken,
            AuthUserResponse user
    ) {
    }
}
