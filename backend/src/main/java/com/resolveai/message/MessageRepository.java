package com.resolveai.message;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findAllByOrganizationIdAndTicketIdOrderByCreatedAtAsc(UUID organizationId, UUID ticketId);
}
