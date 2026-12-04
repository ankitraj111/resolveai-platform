package com.resolveai.organization;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Admin-only REST endpoints for team provisioning, role management, organization settings, and audit logs.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @PostMapping("/members")
    public ResponseEntity<OrganizationDtos.OrganizationMember> addMember(
            @Valid @RequestBody OrganizationDtos.AddMemberRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.addMember(request));
    }

    @PatchMapping("/members/{userId}/role")
    public OrganizationDtos.OrganizationMember updateMemberRole(
            @PathVariable UUID userId,
            @Valid @RequestBody OrganizationDtos.UpdateMemberRoleRequest request
    ) {
        return adminService.updateMemberRole(userId, request);
    }

    @PatchMapping("/organization")
    public OrganizationDtos.OrganizationInfo updateOrganization(
            @Valid @RequestBody OrganizationDtos.UpdateOrganizationRequest request
    ) {
        return adminService.updateOrganization(request);
    }

    @GetMapping("/audit-logs")
    public List<OrganizationDtos.AuditLogEntry> listAuditLogs() {
        return adminService.listAuditLogs();
    }
}
