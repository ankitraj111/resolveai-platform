package com.resolveai.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for OpenAI embeddings and chat completions.
 */
@ConfigurationProperties(prefix = "app.openai")
public record OpenAiProperties(
        String baseUrl,
        String apiKey,
        String chatModel,
        String embeddingModel,
        int embeddingDimensions,
        int timeoutMs,
        int maxRetries,
        long retryDelayMs
) {
}
