package com.resolveai.knowledge;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Extracts text page-by-page from uploaded PDF documents while enforcing page-count limits.
 */
@Service
public class PdfTextExtractor {

    public record PageText(int pageNumber, String text) {
    }

    private final KnowledgeProperties properties;

    public PdfTextExtractor(KnowledgeProperties properties) {
        this.properties = properties;
    }

    public List<PageText> extractPages(InputStream pdfStream) {
        try {
            byte[] bytes = pdfStream.readAllBytes();
            if (bytes.length == 0) {
                throw new KnowledgeProcessingException("Uploaded PDF is empty");
            }
            try (PDDocument document = Loader.loadPDF(bytes)) {
                int pageCount = document.getNumberOfPages();
                if (pageCount == 0) {
                    throw new KnowledgeProcessingException("PDF contains no pages");
                }
                if (pageCount > properties.maxPages()) {
                    throw new KnowledgeProcessingException(
                            "PDF exceeds maximum allowed page limit of " + properties.maxPages()
                    );
                }

                PDFTextStripper stripper = new PDFTextStripper();
                List<PageText> pages = new ArrayList<>();
                for (int page = 1; page <= pageCount; page++) {
                    stripper.setStartPage(page);
                    stripper.setEndPage(page);
                    String raw = stripper.getText(document);
                    String normalized = raw == null ? "" : raw.replaceAll("\\s+", " ").trim();
                    if (!normalized.isEmpty()) {
                        pages.add(new PageText(page, normalized));
                    }
                }
                if (pages.isEmpty()) {
                    throw new KnowledgeProcessingException("No extractable text found in PDF");
                }
                return pages;
            }
        } catch (KnowledgeProcessingException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new KnowledgeProcessingException("Invalid or unreadable PDF file", ex);
        }
    }
}
