package com.resolveai.ai;

import com.resolveai.common.OutboundHttpSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Secure server-side client for OpenAI and Google Gemini embeddings and RAG draft generation.
 * Callers must mask PII via {@link PiiMaskingService} before invoking these methods.
 */
@Service
public class OpenAiClient {

    private static final String DEFAULT_OPENAI_BASE_URL = "https://api.openai.com";
    private static final String DEFAULT_GEMINI_BASE_URL = "https://generativelanguage.googleapis.com";
    private static final String DEFAULT_OPENAI_CHAT_MODEL = "gpt-4o-mini";
    private static final String DEFAULT_OPENAI_EMBEDDING_MODEL = "text-embedding-3-small";
    private static final String DEFAULT_GEMINI_CHAT_MODEL = "gemini-3.5-flash-lite";
    private static final String DEFAULT_GEMINI_EMBEDDING_MODEL = "gemini-embedding-001";

    private final RestClient restClient;
    private final OpenAiProperties properties;

    @Autowired
    public OpenAiClient(RestClient.Builder builder, OpenAiProperties properties) {
        this(
                OutboundHttpSupport.buildRestClient(builder, resolveBaseUrl(properties), properties.timeoutMs(), null),
                properties
        );
    }

    OpenAiClient(RestClient restClient, OpenAiProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public List<Double> createEmbedding(String maskedText) {
        String key = requireApiKey();
        if (maskedText == null || maskedText.isBlank()) {
            throw new IllegalArgumentException("Embedding input text must not be blank");
        }

        List<Double> vector = useGemini(properties)
                ? createGeminiEmbedding(key, maskedText)
                : createOpenAiEmbedding(key, maskedText);

        if (vector == null || vector.size() != properties.embeddingDimensions()) {
            throw new AiServiceException(
                    "Embedding dimension mismatch: expected " + properties.embeddingDimensions()
            );
        }
        return vector;
    }

    public OpenAiDtos.DraftGenerationResult generateDraft(String systemPrompt, String userPrompt) {
        String key = requireApiKey();
        return useGemini(properties)
                ? generateGeminiDraft(key, systemPrompt, userPrompt)
                : generateOpenAiDraft(key, systemPrompt, userPrompt);
    }

    private List<Double> createOpenAiEmbedding(String key, String maskedText) {
        OpenAiDtos.EmbeddingRequest payload = new OpenAiDtos.EmbeddingRequest(
                properties.embeddingModel(),
                maskedText,
                properties.embeddingDimensions()
        );

        OpenAiDtos.EmbeddingResponse response = OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/v1/embeddings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .headers(h -> h.setBearerAuth(key))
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
        return response.data().get(0).embedding();
    }

    private List<Double> createGeminiEmbedding(String key, String maskedText) {
        String model = effectiveEmbeddingModel();
        OpenAiDtos.GeminiEmbedRequest payload = new OpenAiDtos.GeminiEmbedRequest(
                "models/" + model,
                new OpenAiDtos.GeminiContent(null, List.of(new OpenAiDtos.GeminiPart(maskedText))),
                properties.embeddingDimensions()
        );

        OpenAiDtos.GeminiEmbedResponse response = OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/v1beta/models/{model}:embedContent", model)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("x-goog-api-key", key)
                        .body(payload)
                        .retrieve()
                        .body(OpenAiDtos.GeminiEmbedResponse.class),
                properties.maxRetries(),
                properties.retryDelayMs(),
                "Gemini Embeddings",
                AiServiceException::new
        );

        if (response.embedding() == null || response.embedding().values() == null) {
            throw new AiServiceException("Gemini Embeddings returned no vectors");
        }
        return response.embedding().values();
    }

    private OpenAiDtos.DraftGenerationResult generateOpenAiDraft(String key, String systemPrompt, String userPrompt) {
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
                        .headers(h -> h.setBearerAuth(key))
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

    private OpenAiDtos.DraftGenerationResult generateGeminiDraft(String key, String systemPrompt, String userPrompt) {
        String model = effectiveChatModel();
        OpenAiDtos.GeminiGenerateRequest payload = new OpenAiDtos.GeminiGenerateRequest(
                new OpenAiDtos.GeminiContent(null, List.of(new OpenAiDtos.GeminiPart(systemPrompt))),
                List.of(new OpenAiDtos.GeminiContent("user", List.of(new OpenAiDtos.GeminiPart(userPrompt)))),
                new OpenAiDtos.GeminiGenerationConfig(0.2)
        );

        OpenAiDtos.GeminiGenerateResponse response = OutboundHttpSupport.executeWithRetry(
                () -> restClient.post()
                        .uri("/v1beta/models/{model}:generateContent", model)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("x-goog-api-key", key)
                        .body(payload)
                        .retrieve()
                        .body(OpenAiDtos.GeminiGenerateResponse.class),
                properties.maxRetries(),
                properties.retryDelayMs(),
                "Gemini Chat",
                AiServiceException::new
        );

        if (response.candidates() == null || response.candidates().isEmpty()
                || response.candidates().get(0).content() == null
                || response.candidates().get(0).content().parts() == null) {
            throw new AiServiceException("Gemini Chat returned no completion candidates");
        }

        String text = response.candidates().get(0).content().parts().stream()
                .map(OpenAiDtos.GeminiPart::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining());
        if (text.isBlank()) {
            throw new AiServiceException("Gemini Chat returned empty completion text");
        }

        OpenAiDtos.TokenUsage tokenUsage = response.usageMetadata() != null
                ? new OpenAiDtos.TokenUsage(
                        response.usageMetadata().promptTokenCount(),
                        response.usageMetadata().candidatesTokenCount(),
                        response.usageMetadata().totalTokenCount()
                )
                : null;

        return new OpenAiDtos.DraftGenerationResult(
                response.modelVersion() != null ? response.modelVersion() : model,
                text,
                tokenUsage
        );
    }

    private String effectiveChatModel() {
        String configured = properties.chatModel();
        if (useGemini(properties) && (isBlank(configured) || DEFAULT_OPENAI_CHAT_MODEL.equals(configured))) {
            return DEFAULT_GEMINI_CHAT_MODEL;
        }
        return configured;
    }

    private String effectiveEmbeddingModel() {
        String configured = properties.embeddingModel();
        if (useGemini(properties) && (isBlank(configured) || DEFAULT_OPENAI_EMBEDDING_MODEL.equals(configured))) {
            return DEFAULT_GEMINI_EMBEDDING_MODEL;
        }
        return configured;
    }

    private String requireApiKey() {
        String key = resolveApiKey(properties);
        if (isBlank(key)) {
            throw new AiServiceException("AI API key is not configured");
        }
        return key;
    }

    static String resolveBaseUrl(OpenAiProperties props) {
        if (useGemini(props) && (isBlank(props.baseUrl()) || DEFAULT_OPENAI_BASE_URL.equals(props.baseUrl()))) {
            return DEFAULT_GEMINI_BASE_URL;
        }
        return props.baseUrl();
    }

    static boolean useGemini(OpenAiProperties props) {
        if ("gemini".equalsIgnoreCase(props.provider())) {
            return true;
        }
        if ("openai".equalsIgnoreCase(props.provider())) {
            return false;
        }
        String key = resolveApiKey(props);
        if (!isBlank(key) && (key.startsWith("AQ.") || key.startsWith("AIza"))) {
            return true;
        }
        if (!isBlank(props.baseUrl()) && props.baseUrl().contains("generativelanguage.googleapis.com")) {
            return true;
        }
        return isBlank(props.apiKey()) && !isBlank(props.geminiApiKey());
    }

    private static String resolveApiKey(OpenAiProperties props) {
        if (!isBlank(props.apiKey())) {
            return props.apiKey().trim();
        }
        if (!isBlank(props.geminiApiKey())) {
            return props.geminiApiKey().trim();
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
