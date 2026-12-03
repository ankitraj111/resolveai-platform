package com.resolveai.ai;

import com.resolveai.common.Enums;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stores AI Copilot response drafts, PII-masked prompt summaries, citations, and human review status.
 */
@Entity
@Table(name = "ai_generations")
public class AiGeneration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName;

    @Column(name = "masked_input", nullable = false, columnDefinition = "text")
    private String maskedInput;

    @Column(nullable = false, columnDefinition = "text")
    private String response;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Enums.GenerationStatus status = Enums.GenerationStatus.DRAFT;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "source_chunk_ids", nullable = false, columnDefinition = "jsonb")
    private List<Map<String, Object>> sourceChunkIds;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "token_usage", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> tokenUsage;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AiGeneration() {
    }

    public AiGeneration(
            UUID organizationId,
            UUID ticketId,
            String modelName,
            String maskedInput,
            String response,
            List<Map<String, Object>> sourceChunkIds,
            Map<String, Object> tokenUsage
    ) {
        this.organizationId = organizationId;
        this.ticketId = ticketId;
        this.modelName = modelName;
        this.maskedInput = maskedInput;
        this.response = response;
        this.sourceChunkIds = sourceChunkIds != null ? sourceChunkIds : List.of();
        this.tokenUsage = tokenUsage != null ? tokenUsage : Map.of();
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getTicketId() {
        return ticketId;
    }

    public String getModelName() {
        return modelName;
    }

    public String getMaskedInput() {
        return maskedInput;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public Enums.GenerationStatus getStatus() {
        return status;
    }

    public void setStatus(Enums.GenerationStatus status) {
        this.status = status;
    }

    public List<Map<String, Object>> getSourceChunkIds() {
        return sourceChunkIds;
    }

    public Map<String, Object> getTokenUsage() {
        return tokenUsage;
    }

    public UUID getReviewedBy() {
        return reviewedBy;
    }

    public void setReviewedBy(UUID reviewedBy) {
        this.reviewedBy = reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
