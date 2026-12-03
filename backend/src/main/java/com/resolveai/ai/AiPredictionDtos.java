package com.resolveai.ai;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;

/**
 * Request/response DTOs matching ai-service /api/v1/predict JSON contract.
 */
public final class AiPredictionDtos {

    private AiPredictionDtos() {
    }

    public record PredictRequest(
            String title,
            String description
    ) {
    }

    public record PredictResponse(
            String category,
            @JsonProperty("category_confidence") BigDecimal categoryConfidence,
            String sentiment,
            @JsonProperty("predicted_priority") String predictedPriority,
            @JsonProperty("priority_source") String prioritySource,
            @JsonProperty("priority_reasons") List<String> priorityReasons,
            @JsonProperty("model_name") String modelName,
            @JsonProperty("model_version") String modelVersion
    ) {
    }
}
