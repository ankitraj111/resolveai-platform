package com.resolveai.organization;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<Membership, UUID> {

    @EntityGraph(attributePaths = {"organization", "user"})
    Optional<Membership> findFirstByUserIdOrderByCreatedAtAsc(UUID userId);

    @EntityGraph(attributePaths = {"user"})
    List<Membership> findAllByOrganizationIdOrderByCreatedAtAsc(UUID organizationId);

    Optional<Membership> findByOrganizationIdAndUserId(UUID organizationId, UUID userId);
}
