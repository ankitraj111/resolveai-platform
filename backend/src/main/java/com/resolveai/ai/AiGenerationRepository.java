package com.resolveai.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AiGenerationRepository extends JpaRepository<AiGeneration, UUID> {

    List<AiGeneration> findAllByOrganizationIdAndTicketIdOrderByCreatedAtDesc(UUID organizationId, UUID ticketId);

    Optional<AiGeneration> findByIdAndOrganizationId(UUID id, UUID organizationId);

    long countByOrganizationIdAndCreatedAtGreaterThanEqual(UUID organizationId, Instant since);
}
