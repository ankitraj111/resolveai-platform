package com.resolveai.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT configuration properties bound from environment variables.
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long expirationMs
) {
}
