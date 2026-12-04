package com.resolveai.knowledge;

import com.resolveai.ai.OpenAiClient;
import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages organization-scoped PDF uploads, extraction, chunking, embedding ingestion, and deletion.
 */
@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    public record KnowledgeDocumentDto(
            UUID id,
            String filename,
            Enums.DocumentStatus status,
            String errorMessage,
            Integer pageCount,
            Instant createdAt
    ) {
        public static KnowledgeDocumentDto from(KnowledgeDocument doc) {
            return new KnowledgeDocumentDto(
                    doc.getId(),
                    doc.getFilename(),
                    doc.getStatus(),
                    doc.getErrorMessage(),
                    doc.getPageCount(),
                    doc.getCreatedAt()
            );
        }
    }

    private final KnowledgeDocumentRepository documentRepository;
    private final DocumentChunkVectorRepository chunkVectorRepository;
    private final FileStorageService fileStorageService;
    private final PdfTextExtractor pdfTextExtractor;
    private final TextChunker textChunker;
    private final OpenAiClient openAiClient;
    private final AuditLogService auditLogService;

    public KnowledgeService(
            KnowledgeDocumentRepository documentRepository,
            DocumentChunkVectorRepository chunkVectorRepository,
            FileStorageService fileStorageService,
            PdfTextExtractor pdfTextExtractor,
            TextChunker textChunker,
            OpenAiClient openAiClient,
            AuditLogService auditLogService
    ) {
        this.documentRepository = documentRepository;
        this.chunkVectorRepository = chunkVectorRepository;
        this.fileStorageService = fileStorageService;
        this.pdfTextExtractor = pdfTextExtractor;
        this.textChunker = textChunker;
        this.openAiClient = openAiClient;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public KnowledgeDocumentDto uploadAndProcess(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "Uploaded PDF file must not be empty");
        }

        UUID orgId = TenantContext.requireOrganizationId();
        UUID userId = TenantContext.requireUserId();
        String storagePath;
        try {
            storagePath = fileStorageService.store(orgId, file.getOriginalFilename(), file.getInputStream(), file.getSize());
        } catch (KnowledgeProcessingException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DOCUMENT", ex.getMessage());
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_ERROR", "Unable to read uploaded file");
        }

        KnowledgeDocument document = documentRepository.save(
                new KnowledgeDocument(orgId, file.getOriginalFilename(), storagePath)
        );
        document.setStatus(Enums.DocumentStatus.PROCESSING);
        documentRepository.save(document);
        // Flush before raw JDBC inserts into document_chunks so the parent row satisfies FK checks.
        documentRepository.flush();

        try (InputStream storedStream = fileStorageService.load(storagePath)) {
            List<PdfTextExtractor.PageText> pages = pdfTextExtractor.extractPages(storedStream);
            document.setPageCount(pages.size());

            List<TextChunker.DocumentChunkDraft> chunks = textChunker.chunkPages(pages);
            for (TextChunker.DocumentChunkDraft chunk : chunks) {
                List<Double> vector = openAiClient.createEmbedding(chunk.content());
                chunkVectorRepository.insertChunk(
                        orgId,
                        document.getId(),
                        chunk.chunkIndex(),
                        chunk.pageNumber(),
                        chunk.content(),
                        vector
                );
            }

            document.setStatus(Enums.DocumentStatus.READY);
            document.setErrorMessage(null);
            documentRepository.save(document);
        } catch (IOException | RuntimeException ex) {
            log.warn("Knowledge document processing failed for docId={}: {}", document.getId(), ex.getMessage());
            chunkVectorRepository.deleteByDocumentId(orgId, document.getId());
            document.setStatus(Enums.DocumentStatus.FAILED);
            document.setErrorMessage(ex.getMessage());
            documentRepository.save(document);
        }

        auditLogService.record(
                orgId,
                userId,
                "KNOWLEDGE_DOCUMENT_UPLOADED",
                "DOCUMENT",
                document.getId(),
                Map.of("status", document.getStatus().name())
        );
        return KnowledgeDocumentDto.from(document);
    }

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentDto> listDocuments() {
        UUID orgId = TenantContext.requireOrganizationId();
        return documentRepository.findAllByOrganizationIdOrderByCreatedAtDesc(orgId).stream()
                .map(KnowledgeDocumentDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public KnowledgeDocumentDto getDocument(UUID documentId) {
        UUID orgId = TenantContext.requireOrganizationId();
        KnowledgeDocument doc = documentRepository.findByIdAndOrganizationId(documentId, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", "Document not found"));
        return KnowledgeDocumentDto.from(doc);
    }

    @Transactional
    public void deleteDocument(UUID documentId) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID userId = TenantContext.requireUserId();
        KnowledgeDocument doc = documentRepository.findByIdAndOrganizationId(documentId, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DOCUMENT_NOT_FOUND", "Document not found"));

        documentRepository.delete(doc);
        fileStorageService.delete(doc.getStoragePath());
        auditLogService.record(orgId, userId, "KNOWLEDGE_DOCUMENT_DELETED", "DOCUMENT", documentId, Map.of());
    }
}
