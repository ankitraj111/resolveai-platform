package com.resolveai.ai;

import com.resolveai.common.ApiException;
import com.resolveai.organization.Organization;
import com.resolveai.organization.OrganizationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Enforces per-organization daily AI generation quotas to control external LLM spend.
 */
@Service
public class AiQuotaService {

    private final OrganizationRepository organizationRepository;
    private final AiGenerationRepository generationRepository;

    public AiQuotaService(
            OrganizationRepository organizationRepository,
            AiGenerationRepository generationRepository
    ) {
        this.organizationRepository = organizationRepository;
        this.generationRepository = generationRepository;
    }

    @Transactional(readOnly = true)
    public void enforceDailyQuota(UUID organizationId) {
        Organization org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "ORG_NOT_FOUND", "Organization not found"));

        Instant startOfUtcDay = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        long usedToday = generationRepository.countByOrganizationIdAndCreatedAtGreaterThanEqual(organizationId, startOfUtcDay);
        if (usedToday >= org.getDailyAiQuota()) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AI_QUOTA_EXCEEDED",
                    "Daily AI request quota (" + org.getDailyAiQuota() + ") reached for this organization"
            );
        }
    }
}
