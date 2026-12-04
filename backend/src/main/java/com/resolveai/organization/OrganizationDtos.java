package com.resolveai.organization;

import com.resolveai.common.Enums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

/**
 * DTOs for organization metadata, member management, and admin audit trail endpoints.
 */
public final class OrganizationDtos {

    private OrganizationDtos() {
    }

    public record OrganizationInfo(
            UUID id,
            String name,
            String plan,
            int dailyAiQuota,
            Instant createdAt
    ) {
    }

    public record OrganizationMember(
            UUID userId,
            String fullName,
            String email,
            Enums.Role role,
            Instant joinedAt
    ) {
    }

    public record AddMemberRequest(
            @NotBlank(message = "Full name is required")
            @Size(max = 255, message = "Full name must not exceed 255 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Email must be valid")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 128, message = "Password must be between 8 and 128 characters")
            String password,

            @NotNull(message = "Role is required")
            Enums.Role role
    ) {
    }

    public record UpdateMemberRoleRequest(
            @NotNull(message = "Role is required")
            Enums.Role role
    ) {
    }

    public record UpdateOrganizationRequest(
            @NotBlank(message = "Organization name is required")
            @Size(max = 255, message = "Organization name must not exceed 255 characters")
            String name,

            @Min(value = 1, message = "Daily AI quota must be at least 1")
            @Max(value = 10000, message = "Daily AI quota must not exceed 10000")
            int dailyAiQuota
    ) {
    }

    public record AuditLogEntry(
            UUID id,
            String actorEmail,
            String action,
            String resourceType,
            UUID resourceId,
            Instant createdAt
    ) {
    }
}
