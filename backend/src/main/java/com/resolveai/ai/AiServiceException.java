package com.resolveai.ai;

/**
 * Thrown when the external ML inference service fails or times out after bounded retries.
 */
public class AiServiceException extends RuntimeException {

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }

    public AiServiceException(String message) {
        super(message);
    }
}
