package com.resolveai.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Shared outbound HTTP client builder and bounded transient-retry executor
 * used across external service clients (FastAPI ML service, OpenAI API).
 */
public final class OutboundHttpSupport {

    private static final Logger log = LoggerFactory.getLogger(OutboundHttpSupport.class);

    private OutboundHttpSupport() {
    }

    public static RestClient buildRestClient(
            RestClient.Builder builder,
            String baseUrl,
            int timeoutMs,
            Consumer<HttpHeaders> defaultHeaders
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        Duration timeout = Duration.ofMillis(timeoutMs);
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);

        RestClient.Builder configured = builder
                .baseUrl(baseUrl)
                .requestFactory(factory);
        if (defaultHeaders != null) {
            configured.defaultHeaders(defaultHeaders);
        }
        return configured.build();
    }

    public static <T> T executeWithRetry(
            Supplier<T> call,
            int maxRetries,
            long retryDelayMs,
            String serviceName,
            BiFunction<String, Throwable, RuntimeException> errorFactory
    ) {
        int maxAttempts = 1 + Math.max(0, maxRetries);
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                T result = call.get();
                if (result == null) {
                    throw errorFactory.apply(serviceName + " returned an empty response body", null);
                }
                return result;
            } catch (HttpClientErrorException ex) {
                throw errorFactory.apply(serviceName + " rejected request: " + ex.getStatusCode(), ex);
            } catch (HttpServerErrorException | ResourceAccessException ex) {
                log.warn("{} attempt {}/{} failed: {}", serviceName, attempt, maxAttempts, ex.getMessage());
                if (attempt == maxAttempts) {
                    throw errorFactory.apply(serviceName + " unavailable after " + maxAttempts + " attempts", ex);
                }
                sleepBackoff(attempt, retryDelayMs, serviceName, errorFactory);
            }
        }
        throw errorFactory.apply(serviceName + " failed unexpectedly", null);
    }

    private static void sleepBackoff(
            int attempt,
            long retryDelayMs,
            String serviceName,
            BiFunction<String, Throwable, RuntimeException> errorFactory
    ) {
        long delayMs = retryDelayMs * attempt;
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw errorFactory.apply("Interrupted while retrying " + serviceName, ie);
        }
    }
}
