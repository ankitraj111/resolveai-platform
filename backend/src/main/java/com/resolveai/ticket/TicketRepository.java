package com.resolveai.ticket;

import com.resolveai.common.Enums;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    @EntityGraph(attributePaths = {"customer", "assignedUser"})
    Optional<Ticket> findByIdAndOrganizationId(UUID id, UUID organizationId);

    @EntityGraph(attributePaths = {"customer", "assignedUser"})
    @Query("""
            SELECT t FROM Ticket t
            WHERE t.organizationId = :orgId
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:category IS NULL OR LOWER(t.category) = LOWER(:category))
              AND (:search IS NULL OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Ticket> findAllFiltered(
            @Param("orgId") UUID organizationId,
            @Param("status") Enums.TicketStatus status,
            @Param("priority") Enums.Priority priority,
            @Param("category") String category,
            @Param("search") String search,
            Pageable pageable
    );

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
