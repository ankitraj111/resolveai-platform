package com.resolveai.ai;

import com.resolveai.common.Enums;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class AiServiceClientTest {

    private MockRestServiceServer mockServer;
    private AiServiceClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:8000");
        mockServer = MockRestServiceServer.bindTo(builder).build();
        AiServiceProperties props = new AiServiceProperties(
                "http://localhost:8000",
                2000,
                2,
                0L,
                new BigDecimal("0.60")
        );
        client = new AiServiceClient(builder.build(), props);
    }

    @Test
    void predictParsesFastApiResponseSuccessfully() {
        String json = """
                {
                  "category": "Payment",
                  "category_confidence": 0.9123,
                  "sentiment": "NEGATIVE",
                  "predicted_priority": "URGENT",
                  "priority_source": "RULE_BASED",
                  "priority_reasons": ["negative_sentiment", "financial_category_impact"],
                  "model_name": "tfidf-logreg-ticket-classifier",
                  "model_version": "v1.0.0"
                }
                """;

        mockServer.expect(requestTo("http://localhost:8000/api/v1/predict"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiPredictionDtos.PredictResponse response = client.predict("Payment issue", "My payment was deducted");

        assertThat(response.category()).isEqualTo("Payment");
        assertThat(response.categoryConfidence()).isEqualByComparingTo("0.9123");
        assertThat(response.sentiment()).isEqualTo("NEGATIVE");
        assertThat(response.predictedPriority()).isEqualTo("URGENT");
        assertThat(response.prioritySource()).isEqualTo("RULE_BASED");
        assertThat(response.modelVersion()).isEqualTo("v1.0.0");
        mockServer.verify();
    }

    @Test
    void retriesTransient503AndSucceedsOnSecondAttempt() {
        String json = """
                {
                  "category": "Refund",
                  "category_confidence": 0.7500,
                  "sentiment": "NEUTRAL",
                  "predicted_priority": "MEDIUM",
                  "priority_source": "RULE_BASED",
                  "priority_reasons": ["financial_category_impact"],
                  "model_name": "tfidf-logreg-ticket-classifier",
                  "model_version": "v1.0.0"
                }
                """;

        mockServer.expect(requestTo("http://localhost:8000/api/v1/predict"))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
        mockServer.expect(requestTo("http://localhost:8000/api/v1/predict"))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        AiPredictionDtos.PredictResponse response = client.predict("Refund", "Track my refund");

        assertThat(response.category()).isEqualTo("Refund");
        mockServer.verify();
    }

    @Test
    void doesNotRetryOn422ValidationError() {
        mockServer.expect(requestTo("http://localhost:8000/api/v1/predict"))
                .andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY));

        assertThatThrownBy(() -> client.predict(" ", "desc"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("422");
        mockServer.verify();
    }

    @Test
    void determinesNeedsReviewBelowConfidenceThreshold() {
        assertThat(client.determineReviewStatus(new BigDecimal("0.5999"))).isEqualTo(Enums.ReviewStatus.NEEDS_REVIEW);
        assertThat(client.determineReviewStatus(null)).isEqualTo(Enums.ReviewStatus.NEEDS_REVIEW);
        assertThat(client.determineReviewStatus(new BigDecimal("0.6000"))).isEqualTo(Enums.ReviewStatus.NOT_REQUIRED);
    }
}
