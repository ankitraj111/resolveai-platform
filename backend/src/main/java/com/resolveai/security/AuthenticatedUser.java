package com.resolveai.security;

import com.resolveai.common.Enums;

import java.util.UUID;

/**
 * Immutable representation of the authenticated principal extracted from a validated JWT.
 */
public record AuthenticatedUser(
        UUID userId,
        UUID organizationId,
        String email,
        Enums.Role role
) {
}
