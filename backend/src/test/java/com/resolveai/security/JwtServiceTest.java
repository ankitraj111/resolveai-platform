package com.resolveai.security;

import com.resolveai.common.Enums;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String VALID_SECRET = "test-secret-key-at-least-32-bytes-long-123456";

    @Test
    void rejectsShortSecret() {
        JwtProperties props = new JwtProperties("too-short", 60_000L);
        assertThatThrownBy(() -> new JwtService(props))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void generatesAndParsesValidToken() {
        JwtService service = new JwtService(new JwtProperties(VALID_SECRET, 60_000L));
        AuthenticatedUser expected = new AuthenticatedUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "admin@acme.com",
                Enums.Role.ADMIN
        );

        String token = service.generateToken(expected);
        AuthenticatedUser actual = service.parseAndValidate(token);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void rejectsTamperedToken() {
        JwtService service = new JwtService(new JwtProperties(VALID_SECRET, 60_000L));
        AuthenticatedUser user = new AuthenticatedUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "agent@acme.com",
                Enums.Role.AGENT
        );

        String token = service.generateToken(user);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThatThrownBy(() -> service.parseAndValidate(tampered))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = new JwtService(new JwtProperties(VALID_SECRET, -1_000L));
        AuthenticatedUser user = new AuthenticatedUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "viewer@acme.com",
                Enums.Role.VIEWER
        );

        String expiredToken = service.generateToken(user);

        assertThatThrownBy(() -> service.parseAndValidate(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
