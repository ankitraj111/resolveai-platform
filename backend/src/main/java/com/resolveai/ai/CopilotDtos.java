package com.resolveai.ai;

import com.resolveai.common.Enums;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTOs for AI Copilot draft generation, citations, human review, and feedback.
 */
public final class CopilotDtos {

    private CopilotDtos() {
    }

    public record AiCitationDto(
            String chunkId,
            String documentId,
            String documentName,
            Integer pageNumber,
            int chunkIndex,
            String excerpt
    ) {
    }

    public record AiGenerationDto(
            UUID id,
            String modelName,
            String response,
            Enums.GenerationStatus status,
            List<AiCitationDto> citations,
            String reviewedByEmail,
            Instant reviewedAt,
            Instant createdAt
    ) {
    }

    public record ApproveDraftRequest(
            @Size(max = 10000, message = "Edited response must not exceed 10000 characters")
            String editedResponse
    ) {
    }

    public record RejectDraftRequest(
            @Size(max = 2000, message = "Rejection reason must not exceed 2000 characters")
            String reason
    ) {
    }

    public record FeedbackRequest(
            @Size(max = 10000)
            String editedResponse,

            @NotNull(message = "Rating is required")
            @Min(value = 1, message = "Rating must be between 1 and 5")
            @Max(value = 5, message = "Rating must be between 1 and 5")
            Integer rating,

            @Size(max = 2000, message = "Feedback text must not exceed 2000 characters")
            String feedbackText
    ) {
    }
}
