package com.resolveai.organization;

import com.resolveai.audit.AuditLogRepository;
import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.security.TenantContext;
import com.resolveai.user.User;
import com.resolveai.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Admin-only organization operations: team member provisioning, role governance, org settings, and audit logs.
 */
@Service
public class AdminService {

    private final OrganizationRepository organizationRepository;
    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(
            OrganizationRepository organizationRepository,
            MembershipRepository membershipRepository,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository,
            AuditLogService auditLogService,
            PasswordEncoder passwordEncoder
    ) {
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public OrganizationDtos.OrganizationMember addMember(OrganizationDtos.AddMemberRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_EXISTS",
                    "An account with this email already exists"
            );
        }

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORG_NOT_FOUND", "Organization not found"));

        User user = userRepository.save(
                new User(normalizedEmail, passwordEncoder.encode(request.password()), request.fullName().trim())
        );
        Membership membership = membershipRepository.save(
                new Membership(organization, user, request.role())
        );

        auditLogService.record(
                orgId,
                actorUserId,
                "MEMBER_ADDED",
                "USER",
                user.getId(),
                Map.of("role", request.role().name())
        );

        return new OrganizationDtos.OrganizationMember(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                membership.getRole(),
                membership.getCreatedAt()
        );
    }

    @Transactional
    public OrganizationDtos.OrganizationMember updateMemberRole(
            UUID targetUserId,
            OrganizationDtos.UpdateMemberRoleRequest request
    ) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();

        Membership membership = membershipRepository.findByOrganizationIdAndUserId(orgId, targetUserId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MEMBER_NOT_FOUND",
                        "Member does not belong to this organization"
                ));

        if (membership.getRole() == Enums.Role.ADMIN && request.role() != Enums.Role.ADMIN) {
            long adminCount = membershipRepository.findAllByOrganizationIdOrderByCreatedAtAsc(orgId)
                    .stream()
                    .filter(m -> m.getRole() == Enums.Role.ADMIN)
                    .count();
            if (adminCount <= 1) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "LAST_ADMIN_REQUIRED",
                        "At least one ADMIN must remain in the organization"
                );
            }
        }

        membership.setRole(request.role());
        membershipRepository.save(membership);

        auditLogService.record(
                orgId,
                actorUserId,
                "MEMBER_ROLE_UPDATED",
                "USER",
                targetUserId,
                Map.of("role", request.role().name())
        );

        return new OrganizationDtos.OrganizationMember(
                membership.getUser().getId(),
                membership.getUser().getFullName(),
                membership.getUser().getEmail(),
                membership.getRole(),
                membership.getCreatedAt()
        );
    }

    @Transactional
    public OrganizationDtos.OrganizationInfo updateOrganization(OrganizationDtos.UpdateOrganizationRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID actorUserId = TenantContext.requireUserId();

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORG_NOT_FOUND", "Organization not found"));

        organization.setName(request.name().trim());
        organization.setDailyAiQuota(request.dailyAiQuota());
        organizationRepository.save(organization);

        auditLogService.record(
                orgId,
                actorUserId,
                "ORGANIZATION_UPDATED",
                "ORGANIZATION",
                orgId,
                Map.of("dailyAiQuota", request.dailyAiQuota())
        );

        return new OrganizationDtos.OrganizationInfo(
                organization.getId(),
                organization.getName(),
                organization.getPlan(),
                organization.getDailyAiQuota(),
                organization.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<OrganizationDtos.AuditLogEntry> listAuditLogs() {
        UUID orgId = TenantContext.requireOrganizationId();
        Map<UUID, String> emailByUserId = membershipRepository.findAllByOrganizationIdOrderByCreatedAtAsc(orgId)
                .stream()
                .collect(Collectors.toMap(
                        m -> m.getUser().getId(),
                        m -> m.getUser().getEmail(),
                        (a, b) -> a
                ));

        return auditLogRepository.findTop30ByOrganizationIdOrderByCreatedAtDesc(orgId).stream()
                .map(entry -> new OrganizationDtos.AuditLogEntry(
                        entry.getId(),
                        entry.getUserId() != null ? emailByUserId.getOrDefault(entry.getUserId(), "System") : "System",
                        entry.getAction(),
                        entry.getResourceType(),
                        entry.getResourceId(),
                        entry.getCreatedAt()
                ))
                .toList();
    }
}
