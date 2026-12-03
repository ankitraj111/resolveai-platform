package com.resolveai.ai;

import com.resolveai.common.OutboundHttpSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Secure server-side client for OpenAI embeddings and RAG draft generation.
 * Callers must mask PII via {@link PiiMaskingService} before invoking these methods.
 */
@Service
public class OpenAiClient {

    private final RestClient restClient;
    private final OpenAiProperties properties;

    @Autowired
    public OpenAiClient(RestClient.Builder builder, OpenAiProperties properties) {
        this(
                OutboundHttpSupport.buildRestClient(builder, properties.baseUrl(), properties.timeoutMs(), null),
                properties
        );
    }

    OpenAiClient(RestClient restClient, OpenAiProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public List<Double> createEmbedding(String maskedText) {
        requireApiKey();
        if (maskedText == null || maskedText.isBlank()) {
            throw new IllegalArgumentException("Embedding input text must not be blank");
        }

        OpenAiDtos.EmbeddingRequest payload = new OpenAiDtos.EmbeddingRequest(
                properties.embeddingModel(),
                maskedText,
                properties.embeddingDimensions()
        );

        OpenAiDtos.EmbeddingResponse response = OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/v1/embeddings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .headers(h -> h.setBearerAuth(properties.apiKey()))
                        .body(payload)
                        .retrieve()
                        .body(OpenAiDtos.EmbeddingResponse.class),
                properties.maxRetries(),
                properties.retryDelayMs(),
                "OpenAI Embeddings",
                AiServiceException::new
        );

        if (response.data() == null || response.data().isEmpty()) {
            throw new AiServiceException("OpenAI Embeddings returned no vectors");
        }
        List<Double> vector = response.data().get(0).embedding();
        if (vector == null || vector.size() != properties.embeddingDimensions()) {
            throw new AiServiceException(
                    "Embedding dimension mismatch: expected " + properties.embeddingDimensions()
            );
        }
        return vector;
    }

    public OpenAiDtos.DraftGenerationResult generateDraft(String systemPrompt, String userPrompt) {
        requireApiKey();
        OpenAiDtos.ChatRequest payload = new OpenAiDtos.ChatRequest(
                properties.chatModel(),
                List.of(
                        new OpenAiDtos.ChatMessage("system", systemPrompt),
                        new OpenAiDtos.ChatMessage("user", userPrompt)
                ),
                0.2
        );

        OpenAiDtos.ChatResponse response = OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/v1/chat/completions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .headers(h -> h.setBearerAuth(properties.apiKey()))
                        .body(payload)
                        .retrieve()
                        .body(OpenAiDtos.ChatResponse.class),
                properties.maxRetries(),
                properties.retryDelayMs(),
                "OpenAI Chat",
                AiServiceException::new
        );

        if (response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0).message() == null) {
            throw new AiServiceException("OpenAI Chat returned no completion choices");
        }

        return new OpenAiDtos.DraftGenerationResult(
                response.model() != null ? response.model() : properties.chatModel(),
                response.choices().get(0).message().content(),
                response.usage()
        );
    }

    private void requireApiKey() {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new AiServiceException("OpenAI API key is not configured");
        }
    }
}
