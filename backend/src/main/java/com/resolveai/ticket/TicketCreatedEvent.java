package com.resolveai.ticket;

import java.util.UUID;

/**
 * Domain event published after ticket creation commits so async ML analysis sees the committed row.
 */
public record TicketCreatedEvent(
        UUID organizationId,
        UUID ticketId
) {
}
