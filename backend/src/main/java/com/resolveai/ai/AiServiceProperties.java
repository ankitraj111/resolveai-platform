package com.resolveai.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * Configuration properties for the stateless Python FastAPI ML service.
 */
@ConfigurationProperties(prefix = "app.ai-service")
public record AiServiceProperties(
        String baseUrl,
        int timeoutMs,
        int maxRetries,
        long retryDelayMs,
        BigDecimal confidenceThreshold
) {
}
