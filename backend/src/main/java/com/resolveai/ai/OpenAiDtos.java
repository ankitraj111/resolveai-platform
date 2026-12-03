package com.resolveai.ai;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Request/response DTOs for OpenAI /v1/embeddings and /v1/chat/completions APIs.
 */
public final class OpenAiDtos {

    private OpenAiDtos() {
    }

    public record EmbeddingRequest(
            String model,
            String input,
            int dimensions
    ) {
    }

    public record EmbeddingData(
            int index,
            List<Double> embedding
    ) {
    }

    public record EmbeddingResponse(
            String model,
            List<EmbeddingData> data
    ) {
    }

    public record ChatMessage(
            String role,
            String content
    ) {
    }

    public record ChatRequest(
            String model,
            List<ChatMessage> messages,
            double temperature
    ) {
    }

    public record ChatChoice(
            int index,
            ChatMessage message
    ) {
    }

    public record TokenUsage(
            @JsonProperty("prompt_tokens") int promptTokens,
            @JsonProperty("completion_tokens") int completionTokens,
            @JsonProperty("total_tokens") int totalTokens
    ) {
    }

    public record ChatResponse(
            String model,
            List<ChatChoice> choices,
            TokenUsage usage
    ) {
    }

    public record DraftGenerationResult(
            String model,
            String content,
            TokenUsage tokenUsage
    ) {
    }
}
