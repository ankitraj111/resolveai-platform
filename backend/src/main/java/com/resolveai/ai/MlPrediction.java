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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Persists ML classification, sentiment, and rule-based priority outputs per ticket analysis run.
 */
@Entity
@Table(name = "ml_predictions")
public class MlPrediction {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "ticket_id", nullable = false)
    private UUID ticketId;

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName;

    @Column(name = "model_version", nullable = false, length = 64)
    private String modelVersion;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private Enums.Sentiment sentiment;

    @Column(length = 64)
    private String category;

    @Column(name = "category_confidence", precision = 5, scale = 4)
    private BigDecimal categoryConfidence;

    @Enumerated(EnumType.STRING)
    @Column(name = "predicted_priority", length = 32)
    private Enums.Priority predictedPriority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private Enums.PredictionSource source;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected MlPrediction() {
    }

    public MlPrediction(
            UUID organizationId,
            UUID ticketId,
            String modelName,
            String modelVersion,
            Enums.Sentiment sentiment,
            String category,
            BigDecimal categoryConfidence,
            Enums.Priority predictedPriority,
            Enums.PredictionSource source,
            Map<String, Object> metadata
    ) {
        this.organizationId = organizationId;
        this.ticketId = ticketId;
        this.modelName = modelName;
        this.modelVersion = modelVersion;
        this.sentiment = sentiment;
        this.category = category;
        this.categoryConfidence = categoryConfidence;
        this.predictedPriority = predictedPriority;
        this.source = source;
        this.metadata = metadata != null ? metadata : Map.of();
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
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

    public String getModelVersion() {
        return modelVersion;
    }

    public Enums.Sentiment getSentiment() {
        return sentiment;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getCategoryConfidence() {
        return categoryConfidence;
    }

    public Enums.Priority getPredictedPriority() {
        return predictedPriority;
    }

    public Enums.PredictionSource getSource() {
        return source;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
