package com.resolveai.knowledge;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class KnowledgePipelineTest {

    @TempDir
    Path tempDir;

    private KnowledgeProperties defaultProps() {
        return new KnowledgeProperties(1024 * 1024, 50, 80, 20, 0.45);
    }

    @Test
    void storesLoadsAndDeletesPdfSafelyAndBlocksTraversal() throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString(), defaultProps());
        UUID orgId = UUID.randomUUID();
        byte[] pdfBytes = createSamplePdf(1, "Refunds are processed within five business days.");

        String key = storage.store(orgId, "../../evil policy?.pdf", new ByteArrayInputStream(pdfBytes), pdfBytes.length);
        assertThat(key).startsWith(orgId + "/").endsWith("_evil_policy_.pdf");

        try (var loaded = storage.load(key)) {
            assertThat(loaded.readAllBytes()).isEqualTo(pdfBytes);
        }

        storage.delete(key);
        assertThatThrownBy(() -> storage.load(key)).isInstanceOf(KnowledgeProcessingException.class);

        assertThatThrownBy(() -> storage.load("../outside.pdf"))
                .isInstanceOf(KnowledgeProcessingException.class)
                .hasMessageContaining("traversal");
    }

    @Test
    void rejectsNonPdfOrOversizedStreams() {
        KnowledgeProperties tinyLimit = new KnowledgeProperties(16, 50, 80, 20, 0.45);
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString(), tinyLimit);
        UUID orgId = UUID.randomUUID();

        assertThatThrownBy(() -> storage.store(orgId, "notes.txt", new ByteArrayInputStream("hi".getBytes()), 2))
                .isInstanceOf(KnowledgeProcessingException.class)
                .hasMessageContaining(".pdf");

        byte[] tooBig = new byte[32];
        assertThatThrownBy(() -> storage.store(orgId, "big.pdf", new ByteArrayInputStream(tooBig), 10))
                .isInstanceOf(KnowledgeProcessingException.class)
                .hasMessageContaining("exceeds");
    }

    @Test
    void extractsPagesAndCreatesOverlappingChunks() throws Exception {
        KnowledgeProperties props = defaultProps();
        PdfTextExtractor extractor = new PdfTextExtractor(props);
        TextChunker chunker = new TextChunker(props);

        byte[] pdfBytes = createSamplePdf(
                2,
                "Payment duplicate deductions are verified against gateway logs and manually settled within three to five business days."
        );

        List<PdfTextExtractor.PageText> pages = extractor.extractPages(new ByteArrayInputStream(pdfBytes));
        assertThat(pages).hasSize(2);
        assertThat(pages.get(0).pageNumber()).isEqualTo(1);

        List<TextChunker.DocumentChunkDraft> chunks = chunker.chunkPages(pages);
        assertThat(chunks.size()).isGreaterThan(2);
        assertThat(chunks.get(0).chunkIndex()).isZero();
        assertThat(chunks.get(0).content()).isNotBlank();
    }

    @Test
    void enforcesMaxPdfPageLimit() throws Exception {
        KnowledgeProperties onePageMax = new KnowledgeProperties(1024 * 1024, 1, 80, 20, 0.45);
        PdfTextExtractor extractor = new PdfTextExtractor(onePageMax);
        byte[] twoPagePdf = createSamplePdf(2, "Sample text");

        assertThatThrownBy(() -> extractor.extractPages(new ByteArrayInputStream(twoPagePdf)))
                .isInstanceOf(KnowledgeProcessingException.class)
                .hasMessageContaining("page limit");
    }

    @Test
    void extractsDemoKnowledgePdfCleanly() throws Exception {
        Path demoPdf = Path.of("..", "docs", "demo", "resolveai-support-policy.pdf");
        assertThat(Files.exists(demoPdf)).isTrue();

        PdfTextExtractor extractor = new PdfTextExtractor(defaultProps());
        TextChunker chunker = new TextChunker(defaultProps());

        try (var stream = Files.newInputStream(demoPdf)) {
            var pages = extractor.extractPages(stream);
            assertThat(pages).hasSize(2);
            assertThat(pages.get(0).text()).contains("Duplicate Payment Deductions");
            assertThat(pages.get(1).text()).contains("Refund Timelines");

            var chunks = chunker.chunkPages(pages);
            assertThat(chunks).isNotEmpty();
        }
    }

    private byte[] createSamplePdf(int pageCount, String bodyText) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (int i = 0; i < pageCount; i++) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, 12);
                    cs.newLineAtOffset(50, 700);
                    cs.showText("Page " + (i + 1) + ": " + bodyText);
                    cs.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
