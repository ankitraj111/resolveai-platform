package com.resolveai.organization;

import com.resolveai.common.Enums;

import java.time.Instant;
import java.util.UUID;

/**
 * DTOs for organization metadata and member listing endpoints.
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
}
