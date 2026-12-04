package com.resolveai.ticket;

import com.resolveai.ai.MlPrediction;
import com.resolveai.common.Enums;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request and response DTOs for Ticket Management endpoints, aligned with frontend ticket types.
 */
public final class TicketDtos {

    private TicketDtos() {
    }

    public record CreateTicketRequest(
            @NotBlank(message = "Ticket title is required")
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title,

            @NotBlank(message = "Ticket description is required")
            @Size(max = 10000, message = "Description must not exceed 10000 characters")
            String description,

            @NotBlank(message = "Customer name is required")
            @Size(max = 255, message = "Customer name must not exceed 255 characters")
            String customerName,

            @NotBlank(message = "Customer email is required")
            @Email(message = "Customer email must be valid")
            String customerEmail
    ) {
    }

    public record UpdateTicketRequest(
            @NotBlank(message = "Ticket title is required")
            @Size(max = 255, message = "Title must not exceed 255 characters")
            String title,

            @NotBlank(message = "Ticket description is required")
            @Size(max = 10000, message = "Description must not exceed 10000 characters")
            String description,

            Enums.Priority priority,

            @Size(max = 64, message = "Category must not exceed 64 characters")
            String category
    ) {
    }

    public record UpdateStatusRequest(
            @NotNull(message = "Status is required")
            Enums.TicketStatus status,

            @Size(max = 5000, message = "Resolution note must not exceed 5000 characters")
            String resolutionNote
    ) {
    }

    public record AssignTicketRequest(
            @NotNull(message = "Assigned user ID is required")
            UUID assignedUserId
    ) {
    }

    public record MlPredictionDto(
            UUID id,
            String modelName,
            String modelVersion,
            Enums.Sentiment sentiment,
            String category,
            BigDecimal categoryConfidence,
            Enums.Priority predictedPriority,
            Enums.PredictionSource source,
            Instant createdAt
    ) {
        public static MlPredictionDto from(MlPrediction p) {
            return new MlPredictionDto(
                    p.getId(),
                    p.getModelName(),
                    p.getModelVersion(),
                    p.getSentiment(),
                    p.getCategory(),
                    p.getCategoryConfidence(),
                    p.getPredictedPriority(),
                    p.getSource(),
                    p.getCreatedAt()
            );
        }
    }

    public record TicketSummary(
            UUID id,
            String title,
            String description,
            String customerName,
            String customerEmail,
            String category,
            Enums.Priority priority,
            Enums.TicketStatus status,
            Enums.ReviewStatus reviewStatus,
            Enums.AnalysisStatus analysisStatus,
            String assignedUserName,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static TicketSummary from(Ticket t) {
            return new TicketSummary(
                    t.getId(),
                    t.getTitle(),
                    t.getDescription(),
                    t.getCustomer().getName(),
                    t.getCustomer().getEmail(),
                    t.getCategory(),
                    t.getPriority(),
                    t.getStatus(),
                    t.getReviewStatus(),
                    t.getAnalysisStatus(),
                    t.getAssignedUser() != null ? t.getAssignedUser().getFullName() : null,
                    t.getCreatedAt(),
                    t.getUpdatedAt()
            );
        }
    }

    public record CreateMessageRequest(
            @NotBlank(message = "Message content is required")
            @Size(max = 10000, message = "Message content must not exceed 10000 characters")
            String content,

            @Size(max = 32, message = "Sender type must not exceed 32 characters")
            String senderType
    ) {
    }

    public record MessageDto(
            UUID id,
            String senderType,
            String senderName,
            String content,
            Instant createdAt
    ) {
    }

    public record TicketDetail(
            UUID id,
            String title,
            String description,
            String customerName,
            String customerEmail,
            String category,
            Enums.Priority priority,
            Enums.TicketStatus status,
            Enums.ReviewStatus reviewStatus,
            Enums.AnalysisStatus analysisStatus,
            UUID assignedUserId,
            String assignedUserName,
            Instant createdAt,
            Instant updatedAt,
            String analysisError,
            String resolutionNote,
            Instant resolvedAt,
            MlPredictionDto latestPrediction
    ) {
        public static TicketDetail from(Ticket t, MlPrediction latest) {
            return new TicketDetail(
                    t.getId(),
                    t.getTitle(),
                    t.getDescription(),
                    t.getCustomer().getName(),
                    t.getCustomer().getEmail(),
                    t.getCategory(),
                    t.getPriority(),
                    t.getStatus(),
                    t.getReviewStatus(),
                    t.getAnalysisStatus(),
                    t.getAssignedUser() != null ? t.getAssignedUser().getId() : null,
                    t.getAssignedUser() != null ? t.getAssignedUser().getFullName() : null,
                    t.getCreatedAt(),
                    t.getUpdatedAt(),
                    t.getAnalysisError(),
                    t.getResolutionNote(),
                    t.getResolvedAt(),
                    latest != null ? MlPredictionDto.from(latest) : null
            );
        }
    }

    public record PageResponse<T>(
            List<T> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
    }
}
