package com.resolveai.ai;

import com.resolveai.ticket.TicketEmbeddingVectorRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for AI Copilot draft generation, similar resolved tickets, and human review.
 */
@RestController
@RequestMapping("/api")
public class CopilotController {

    private final CopilotService copilotService;

    public CopilotController(CopilotService copilotService) {
        this.copilotService = copilotService;
    }

    @PostMapping("/tickets/{id}/generate-response")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<CopilotDtos.AiGenerationDto> generateResponse(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED).body(copilotService.generateDraft(id));
    }

    @GetMapping("/tickets/{id}/generations")
    public List<CopilotDtos.AiGenerationDto> listGenerations(@PathVariable UUID id) {
        return copilotService.listGenerations(id);
    }

    @GetMapping("/tickets/{id}/similar")
    public List<TicketEmbeddingVectorRepository.SimilarTicketMatch> similarTickets(@PathVariable UUID id) {
        return copilotService.findSimilarResolvedTickets(id);
    }

    @PostMapping("/ai-generations/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public CopilotDtos.AiGenerationDto approve(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) CopilotDtos.ApproveDraftRequest request
    ) {
        return copilotService.approveDraft(id, request);
    }

    @PostMapping("/ai-generations/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public CopilotDtos.AiGenerationDto reject(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) CopilotDtos.RejectDraftRequest request
    ) {
        return copilotService.rejectDraft(id, request);
    }

    @PostMapping("/ai-generations/{id}/feedback")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<Void> feedback(
            @PathVariable UUID id,
            @Valid @RequestBody CopilotDtos.FeedbackRequest request
    ) {
        copilotService.submitFeedback(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
