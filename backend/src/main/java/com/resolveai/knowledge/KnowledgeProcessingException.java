package com.resolveai.knowledge;

/**
 * Thrown when file storage, PDF validation, or text extraction fails.
 */
public class KnowledgeProcessingException extends RuntimeException {

    public KnowledgeProcessingException(String message) {
        super(message);
    }

    public KnowledgeProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
