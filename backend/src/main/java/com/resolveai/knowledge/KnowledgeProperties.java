package com.resolveai.knowledge;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration limits and chunking parameters for Knowledge Base PDF ingestion and RAG.
 */
@ConfigurationProperties(prefix = "app.knowledge")
public record KnowledgeProperties(
        long maxFileSizeBytes,
        int maxPages,
        int chunkSize,
        int chunkOverlap,
        double similarityThreshold
) {
}
