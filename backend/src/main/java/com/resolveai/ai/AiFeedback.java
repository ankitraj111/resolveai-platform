package com.resolveai.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Captures human agent edits, ratings, and feedback on AI response drafts.
 */
@Entity
@Table(name = "ai_feedback")
public class AiFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Column(name = "generation_id", nullable = false)
    private UUID generationId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "original_response", nullable = false, columnDefinition = "text")
    private String originalResponse;

    @Column(name = "edited_response", columnDefinition = "text")
    private String editedResponse;

    private Integer rating;

    @Column(name = "feedback_text", columnDefinition = "text")
    private String feedbackText;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected AiFeedback() {
    }

    public AiFeedback(
            UUID organizationId,
            UUID ticketId,
            UUID generationId,
            UUID userId,
            String originalResponse,
            String editedResponse,
            Integer rating,
            String feedbackText
    ) {
        this.organizationId = organizationId;
        this.ticketId = ticketId;
        this.generationId = generationId;
        this.userId = userId;
        this.originalResponse = originalResponse;
        this.editedResponse = editedResponse;
        this.rating = rating;
        this.feedbackText = feedbackText;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getGenerationId() {
        return generationId;
    }

    public Integer getRating() {
        return rating;
    }
}
