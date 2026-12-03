package com.resolveai.organization;

import com.resolveai.common.ApiException;
import com.resolveai.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Tenant-scoped organization endpoints deriving organization ID solely from verified JWT context.
 */
@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final OrganizationRepository organizationRepository;
    private final MembershipRepository membershipRepository;

    public OrganizationController(
            OrganizationRepository organizationRepository,
            MembershipRepository membershipRepository
    ) {
        this.organizationRepository = organizationRepository;
        this.membershipRepository = membershipRepository;
    }

    @GetMapping("/current")
    @Transactional(readOnly = true)
    public OrganizationDtos.OrganizationInfo currentOrganization() {
        UUID orgId = TenantContext.requireOrganizationId();
        Organization org = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORG_NOT_FOUND", "Organization not found"));
        return new OrganizationDtos.OrganizationInfo(
                org.getId(),
                org.getName(),
                org.getPlan(),
                org.getDailyAiQuota(),
                org.getCreatedAt()
        );
    }

    @GetMapping("/members")
    @Transactional(readOnly = true)
    public List<OrganizationDtos.OrganizationMember> members() {
        UUID orgId = TenantContext.requireOrganizationId();
        return membershipRepository.findAllByOrganizationIdOrderByCreatedAtAsc(orgId).stream()
                .map(m -> new OrganizationDtos.OrganizationMember(
                        m.getUser().getId(),
                        m.getUser().getFullName(),
                        m.getUser().getEmail(),
                        m.getRole(),
                        m.getCreatedAt()
                ))
                .toList();
    }
}
