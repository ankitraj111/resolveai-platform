package com.resolveai.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MlPredictionRepository extends JpaRepository<MlPrediction, UUID> {

    Optional<MlPrediction> findFirstByOrganizationIdAndTicketIdOrderByCreatedAtDesc(UUID organizationId, UUID ticketId);

    List<MlPrediction> findAllByOrganizationIdAndTicketIdOrderByCreatedAtDesc(UUID organizationId, UUID ticketId);
}
