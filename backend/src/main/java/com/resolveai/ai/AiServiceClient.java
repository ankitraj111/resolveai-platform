package com.resolveai.ai;

import com.resolveai.common.Enums;
import com.resolveai.common.OutboundHttpSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

/**
 * HTTP client for the stateless FastAPI ML inference service with explicit timeouts,
 * bounded transient retries, and confidence-based human review evaluation.
 */
@Service
public class AiServiceClient {

    private final RestClient restClient;
    private final AiServiceProperties properties;

    @Autowired
    public AiServiceClient(RestClient.Builder builder, AiServiceProperties properties) {
        this(
                OutboundHttpSupport.buildRestClient(builder, properties.baseUrl(), properties.timeoutMs(), null),
                properties
        );
    }

    AiServiceClient(RestClient restClient, AiServiceProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public AiPredictionDtos.PredictResponse predict(String title, String description) {
        AiPredictionDtos.PredictRequest payload = new AiPredictionDtos.PredictRequest(title, description);
        return OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/api/v1/predict")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .body(AiPredictionDtos.PredictResponse.class),
                properties.maxRetries(),
                properties.retryDelayMs(),
                "AI service",
                AiServiceException::new
        );
    }

    public Enums.ReviewStatus determineReviewStatus(BigDecimal confidence) {
        if (confidence == null || confidence.compareTo(properties.confidenceThreshold()) < 0) {
            return Enums.ReviewStatus.NEEDS_REVIEW;
        }
        return Enums.ReviewStatus.NOT_REQUIRED;
    }
}
