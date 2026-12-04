package com.resolveai.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

/**
 * Configuration properties for LLM embeddings and chat completions (OpenAI and Google Gemini).
 */
@ConfigurationProperties(prefix = "app.openai")
public record OpenAiProperties(
        String provider,
        String baseUrl,
        String apiKey,
        String geminiApiKey,
        String chatModel,
        String embeddingModel,
        int embeddingDimensions,
        int timeoutMs,
        int maxRetries,
        long retryDelayMs
) {

    @ConstructorBinding
    public OpenAiProperties {
    }

    public OpenAiProperties(
            String baseUrl,
            String apiKey,
            String chatModel,
            String embeddingModel,
            int embeddingDimensions,
            int timeoutMs,
            int maxRetries,
            long retryDelayMs
    ) {
        this("auto", baseUrl, apiKey, null, chatModel, embeddingModel, embeddingDimensions, timeoutMs, maxRetries, retryDelayMs);
    }
}
