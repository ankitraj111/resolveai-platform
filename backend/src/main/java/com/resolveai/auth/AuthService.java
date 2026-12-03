package com.resolveai.auth;

import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.organization.Membership;
import com.resolveai.organization.MembershipRepository;
import com.resolveai.organization.Organization;
import com.resolveai.organization.OrganizationRepository;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.JwtService;
import com.resolveai.security.LoginRateLimiter;
import com.resolveai.user.User;
import com.resolveai.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Map;

/**
 * Handles organization workspace registration, password verification, rate limiting, and JWT issuance.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final MembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditLogService auditLogService;

    public AuthService(
            UserRepository userRepository,
            OrganizationRepository organizationRepository,
            MembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginRateLimiter loginRateLimiter,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request, String clientIp) {
        if (!loginRateLimiter.tryAcquire("register:" + clientIp)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many registration attempts. Please retry later.");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "An account with this email already exists");
        }

        Organization organization = organizationRepository.save(
                new Organization(request.organizationName().trim(), "FREE", 100)
        );
        User user = userRepository.save(
                new User(normalizedEmail, passwordEncoder.encode(request.password()), request.fullName().trim())
        );
        Membership membership = membershipRepository.save(
                new Membership(organization, user, Enums.Role.ADMIN)
        );

        auditLogService.record(
                organization.getId(),
                user.getId(),
                "WORKSPACE_REGISTERED",
                "ORGANIZATION",
                organization.getId(),
                Map.of("role", membership.getRole().name())
        );

        return issueAuthResponse(user, organization, membership.getRole());
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request, String clientIp) {
        if (!loginRateLimiter.tryAcquire("login:" + clientIp)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many login attempts. Please wait a minute.");
        }

        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(AuthService::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        Membership membership = membershipRepository.findFirstByUserIdOrderByCreatedAtAsc(user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "NO_MEMBERSHIP", "User does not belong to any organization"));

        return issueAuthResponse(user, membership.getOrganization(), membership.getRole());
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthUserResponse currentUserProfile(AuthenticatedUser principal) {
        Membership membership = membershipRepository
                .findByOrganizationIdAndUserId(principal.organizationId(), principal.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "MEMBERSHIP_NOT_FOUND", "Organization membership not found"));

        return new AuthDtos.AuthUserResponse(
                membership.getUser().getId(),
                membership.getOrganization().getId(),
                membership.getUser().getEmail(),
                membership.getUser().getFullName(),
                membership.getOrganization().getName(),
                membership.getRole()
        );
    }

    private AuthDtos.AuthResponse issueAuthResponse(User user, Organization organization, Enums.Role role) {
        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), organization.getId(), user.getEmail(), role);
        String token = jwtService.generateToken(principal);
        AuthDtos.AuthUserResponse profile = new AuthDtos.AuthUserResponse(
                user.getId(),
                organization.getId(),
                user.getEmail(),
                user.getFullName(),
                organization.getName(),
                role
        );
        return new AuthDtos.AuthResponse(token, profile);
    }

    private static ApiException invalidCredentials() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
    }
}
