package com.resolveai.knowledge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, UUID> {

    List<KnowledgeDocument> findAllByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    Optional<KnowledgeDocument> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
