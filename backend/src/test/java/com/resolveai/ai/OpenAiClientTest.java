package com.resolveai.ai;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAiClientTest {

    private OpenAiProperties propsWithKey(String apiKey, int dimensions) {
        return new OpenAiProperties(
                "https://api.openai.com",
                apiKey,
                "gpt-4o-mini",
                "text-embedding-3-small",
                dimensions,
                5000,
                1,
                0L
        );
    }

    @Test
    void failsFastWhenApiKeyIsMissing() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("  ", 3));

        assertThatThrownBy(() -> client.createEmbedding("masked text"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("API key");
        server.verify();
    }

    @Test
    void createsEmbeddingAndValidatesDimensions() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("sk-test-key", 3));

        server.expect(requestTo("https://api.openai.com/v1/embeddings"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk-test-key"))
                .andRespond(withSuccess(
                        """
                        {
                          "model": "text-embedding-3-small",
                          "data": [ { "index": 0, "embedding": [0.1, 0.2, 0.3] } ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        List<Double> vector = client.createEmbedding("My payment was deducted");
        assertThat(vector).containsExactly(0.1, 0.2, 0.3);
        server.verify();
    }

    @Test
    void rejectsEmbeddingDimensionMismatch() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("sk-test-key", 1536));

        server.expect(requestTo("https://api.openai.com/v1/embeddings"))
                .andRespond(withSuccess(
                        """
                        {
                          "model": "text-embedding-3-small",
                          "data": [ { "index": 0, "embedding": [0.1, 0.2] } ]
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        assertThatThrownBy(() -> client.createEmbedding("masked text"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("dimension mismatch");
        server.verify();
    }

    @Test
    void failsFastOn429RateLimitWithoutRetrying() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("sk-test-key", 1536));

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        assertThatThrownBy(() -> client.generateDraft("sys", "usr"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("429");
        server.verify();
    }

    @Test
    void retriesOn502AndSucceedsWithTokenUsage() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("sk-test-key", 1536));

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY));
        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk-test-key"))
                .andRespond(withSuccess(
                        """
                        {
                          "model": "gpt-4o-mini",
                          "choices": [
                            { "index": 0, "message": { "role": "assistant", "content": "We are reviewing your payment deduction." } }
                          ],
                          "usage": { "prompt_tokens": 120, "completion_tokens": 25, "total_tokens": 145 }
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        OpenAiDtos.DraftGenerationResult result = client.generateDraft("sys", "usr");
        assertThat(result.model()).isEqualTo("gpt-4o-mini");
        assertThat(result.content()).isEqualTo("We are reviewing your payment deduction.");
        assertThat(result.tokenUsage().totalTokens()).isEqualTo(145);
        server.verify();
    }

    @Test
    void generatesDraftSuccessfullyWithTokenUsage() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.openai.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        OpenAiClient client = new OpenAiClient(builder.build(), propsWithKey("sk-test-key", 1536));

        server.expect(requestTo("https://api.openai.com/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer sk-test-key"))
                .andRespond(withSuccess(
                        """
                        {
                          "model": "gpt-4o-mini",
                          "choices": [
                            { "index": 0, "message": { "role": "assistant", "content": "We are reviewing your payment deduction." } }
                          ],
                          "usage": { "prompt_tokens": 120, "completion_tokens": 25, "total_tokens": 145 }
                        }
                        """,
                        MediaType.APPLICATION_JSON
                ));

        OpenAiDtos.DraftGenerationResult result = client.generateDraft("sys", "usr");
        assertThat(result.model()).isEqualTo("gpt-4o-mini");
        assertThat(result.content()).isEqualTo("We are reviewing your payment deduction.");
        assertThat(result.tokenUsage().totalTokens()).isEqualTo(145);
        server.verify();
    }
}
