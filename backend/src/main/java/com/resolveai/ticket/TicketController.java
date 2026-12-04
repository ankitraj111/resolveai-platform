package com.resolveai.ticket;

import com.resolveai.common.Enums;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Organization-scoped REST controller for ticket CRUD, status workflow, and ML analysis triggers.
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<TicketDtos.TicketSummary> createTicket(
            @Valid @RequestBody TicketDtos.CreateTicketRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.createTicket(request));
    }

    @GetMapping
    public TicketDtos.PageResponse<TicketDtos.TicketSummary> listTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Enums.TicketStatus status,
            @RequestParam(required = false) Enums.Priority priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search
    ) {
        return ticketService.listTickets(page, size, status, priority, category, search);
    }

    @GetMapping("/{id}")
    public TicketDtos.TicketDetail getTicket(@PathVariable UUID id) {
        return ticketService.getTicket(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public TicketDtos.TicketDetail updateTicket(
            @PathVariable UUID id,
            @Valid @RequestBody TicketDtos.UpdateTicketRequest request
    ) {
        return ticketService.updateTicket(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public TicketDtos.TicketDetail updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody TicketDtos.UpdateStatusRequest request
    ) {
        return ticketService.updateStatus(id, request);
    }

    @PatchMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public TicketDtos.TicketDetail assignTicket(
            @PathVariable UUID id,
            @Valid @RequestBody TicketDtos.AssignTicketRequest request
    ) {
        return ticketService.assignTicket(id, request);
    }

    @PostMapping("/{id}/analyze")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<Void> runAnalysis(@PathVariable UUID id) {
        ticketService.triggerAnalysis(id);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{id}/predictions")
    public List<TicketDtos.MlPredictionDto> listPredictions(@PathVariable UUID id) {
        return ticketService.listPredictions(id);
    }

    @GetMapping("/{id}/messages")
    public List<TicketDtos.MessageDto> listMessages(@PathVariable UUID id) {
        return ticketService.listMessages(id);
    }

    @PostMapping("/{id}/messages")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<TicketDtos.MessageDto> addMessage(
            @PathVariable UUID id,
            @Valid @RequestBody TicketDtos.CreateMessageRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.addMessage(id, request));
    }
}
