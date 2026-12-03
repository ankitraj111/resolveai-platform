package com.resolveai.auth;

import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.organization.Membership;
import com.resolveai.organization.MembershipRepository;
import com.resolveai.organization.Organization;
import com.resolveai.organization.OrganizationRepository;
import com.resolveai.security.JwtProperties;
import com.resolveai.security.JwtService;
import com.resolveai.security.LoginRateLimiter;
import com.resolveai.user.User;
import com.resolveai.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private MembershipRepository membershipRepository;
    @Mock
    private AuditLogService auditLogService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private LoginRateLimiter rateLimiter;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(new JwtProperties("unit-test-jwt-secret-key-at-least-32-bytes", 60_000L));
        rateLimiter = new LoginRateLimiter();
        authService = new AuthService(
                userRepository,
                organizationRepository,
                membershipRepository,
                passwordEncoder,
                jwtService,
                rateLimiter,
                auditLogService
        );
    }

    @Test
    void registerCreatesOrganizationAdminUserJwtAndAuditLog() {
        when(userRepository.existsByEmailIgnoreCase("ankit@acme.com")).thenReturn(false);
        when(organizationRepository.save(any(Organization.class))).thenAnswer(inv -> {
            Organization org = inv.getArgument(0);
            org.setId(UUID.randomUUID());
            return org;
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(UUID.randomUUID());
            return user;
        });
        when(membershipRepository.save(any(Membership.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthDtos.AuthResponse response = authService.register(
                new AuthDtos.RegisterRequest("Acme Support", "Ankit Raj", "Ankit@Acme.com", "StrongPass#2026"),
                "127.0.0.1"
        );

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("ankit@acme.com");
        assertThat(response.user().role()).isEqualTo(Enums.Role.ADMIN);
        assertThat(response.user().organizationName()).isEqualTo("Acme Support");

        var parsed = jwtService.parseAndValidate(response.accessToken());
        assertThat(parsed.organizationId()).isEqualTo(response.user().organizationId());
        verify(auditLogService).record(
                eq(response.user().organizationId()),
                eq(response.user().userId()),
                eq("WORKSPACE_REGISTERED"),
                eq("ORGANIZATION"),
                eq(response.user().organizationId()),
                any()
        );
    }

    @Test
    void registerRejectsDuplicateEmailWith409() {
        when(userRepository.existsByEmailIgnoreCase("taken@acme.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new AuthDtos.RegisterRequest("Acme", "Ankit", "taken@acme.com", "StrongPass#2026"),
                "127.0.0.1"
        ))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void loginVerifiesBcryptPasswordAndRejectsInvalidPassword() {
        UUID orgId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Organization org = new Organization("Acme", "FREE", 100);
        org.setId(orgId);
        User user = new User("agent@acme.com", passwordEncoder.encode("Correct#123"), "Agent");
        user.setId(userId);
        Membership membership = new Membership(org, user, Enums.Role.AGENT);

        when(userRepository.findByEmailIgnoreCase("agent@acme.com")).thenReturn(Optional.of(user));
        when(membershipRepository.findFirstByUserIdOrderByCreatedAtAsc(userId)).thenReturn(Optional.of(membership));

        AuthDtos.AuthResponse ok = authService.login(new AuthDtos.LoginRequest("agent@acme.com", "Correct#123"), "10.0.0.1");
        assertThat(ok.user().organizationId()).isEqualTo(orgId);
        assertThat(ok.user().role()).isEqualTo(Enums.Role.AGENT);

        assertThatThrownBy(() -> authService.login(new AuthDtos.LoginRequest("agent@acme.com", "Wrong"), "10.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
