package com.resolveai.security;

import java.util.Optional;
import java.util.UUID;

/**
 * Holds the authenticated tenant context for the current request thread.
 * Tenant IDs are populated exclusively from verified JWT/membership claims.
 */
public final class TenantContext {

    private static final ThreadLocal<AuthenticatedUser> CURRENT_USER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(AuthenticatedUser user) {
        CURRENT_USER.set(user);
    }

    public static Optional<AuthenticatedUser> getCurrentUser() {
        return Optional.ofNullable(CURRENT_USER.get());
    }

    public static UUID requireOrganizationId() {
        return getCurrentUser()
                .map(AuthenticatedUser::organizationId)
                .orElseThrow(() -> new IllegalStateException("No authenticated organization context present"));
    }

    public static UUID requireUserId() {
        return getCurrentUser()
                .map(AuthenticatedUser::userId)
                .orElseThrow(() -> new IllegalStateException("No authenticated user context present"));
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
