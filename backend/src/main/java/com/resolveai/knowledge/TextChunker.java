package com.resolveai.knowledge;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits extracted PDF page text into overlapping chunks for embedding and RAG retrieval.
 */
@Service
public class TextChunker {

    public record DocumentChunkDraft(int chunkIndex, int pageNumber, String content) {
    }

    private final KnowledgeProperties properties;

    public TextChunker(KnowledgeProperties properties) {
        this.properties = properties;
    }

    public List<DocumentChunkDraft> chunkPages(List<PdfTextExtractor.PageText> pages) {
        int chunkSize = properties.chunkSize();
        int overlap = properties.chunkOverlap();
        if (chunkSize <= 0 || overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("Invalid chunk configuration: chunkSize must exceed overlap >= 0");
        }

        List<DocumentChunkDraft> chunks = new ArrayList<>();
        int globalIndex = 0;

        for (PdfTextExtractor.PageText page : pages) {
            String text = page.text();
            if (text == null || text.isBlank()) {
                continue;
            }
            int start = 0;
            while (start < text.length()) {
                int end = Math.min(start + chunkSize, text.length());
                if (end < text.length()) {
                    int lastSpace = text.lastIndexOf(' ', end);
                    if (lastSpace > start + (chunkSize / 2)) {
                        end = lastSpace;
                    }
                }

                String slice = text.substring(start, end).trim();
                if (!slice.isEmpty()) {
                    chunks.add(new DocumentChunkDraft(globalIndex++, page.pageNumber(), slice));
                }

                if (end >= text.length()) {
                    break;
                }
                int nextStart = Math.max(start + 1, end - overlap);
                start = nextStart;
            }
        }
        return chunks;
    }
}
