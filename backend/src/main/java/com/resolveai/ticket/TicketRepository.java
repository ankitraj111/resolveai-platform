package com.resolveai.ticket;

import com.resolveai.common.Enums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID>, JpaSpecificationExecutor<Ticket> {

    @EntityGraph(attributePaths = {"customer", "assignedUser"})
    Optional<Ticket> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @EntityGraph(attributePaths = {"customer", "assignedUser"})
    @Override
    Page<Ticket> findAll(Specification<Ticket> spec, Pageable pageable);

    @Modifying
    @Query("""
            UPDATE Ticket t
            SET t.analysisStatus = com.resolveai.common.Enums$AnalysisStatus.FAILED,
                t.analysisError = :reason
            WHERE t.analysisStatus = com.resolveai.common.Enums$AnalysisStatus.PROCESSING
              AND t.updatedAt < :cutoff
            """)
    int recoverStaleProcessingTickets(@Param("cutoff") Instant cutoff, @Param("reason") String reason);
}
