package com.resolveai.knowledge;

import com.resolveai.ai.AiServiceException;
import com.resolveai.ai.OpenAiClient;
import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KnowledgeServiceTest {

    @Mock
    private KnowledgeDocumentRepository documentRepository;
    @Mock
    private DocumentChunkVectorRepository chunkVectorRepository;
    @Mock
    private FileStorageService fileStorageService;
    @Mock
    private PdfTextExtractor pdfTextExtractor;
    @Mock
    private TextChunker textChunker;
    @Mock
    private OpenAiClient openAiClient;
    @Mock
    private AuditLogService auditLogService;

    private KnowledgeService knowledgeService;
    private UUID orgId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        userId = UUID.randomUUID();
        TenantContext.set(new AuthenticatedUser(userId, orgId, "agent@acme.com", Enums.Role.AGENT));
        knowledgeService = new KnowledgeService(
                documentRepository,
                chunkVectorRepository,
                fileStorageService,
                pdfTextExtractor,
                textChunker,
                openAiClient,
                auditLogService
        );
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void cleansPartialChunksAndMarksFailedWhenEmbeddingFailsMidway() {
        UUID docId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile("file", "policy.pdf", "application/pdf", new byte[]{1, 2, 3});

        when(fileStorageService.store(eq(orgId), eq("policy.pdf"), any(), anyLong())).thenReturn(orgId + "/policy.pdf");
        when(documentRepository.save(any(KnowledgeDocument.class))).thenAnswer(inv -> {
            KnowledgeDocument d = inv.getArgument(0);
            if (d.getId() == null) d.setId(docId);
            return d;
        });
        when(fileStorageService.load(orgId + "/policy.pdf")).thenReturn(new ByteArrayInputStream(new byte[]{1, 2, 3}));
        when(pdfTextExtractor.extractPages(any())).thenReturn(List.of(new PdfTextExtractor.PageText(1, "Page 1")));
        when(textChunker.chunkPages(any())).thenReturn(List.of(
                new TextChunker.DocumentChunkDraft(0, 1, "Chunk one"),
                new TextChunker.DocumentChunkDraft(1, 1, "Chunk two")
        ));
        when(openAiClient.createEmbedding("Chunk one")).thenReturn(List.of(0.1, 0.2));
        when(openAiClient.createEmbedding("Chunk two")).thenThrow(new AiServiceException("OpenAI timeout"));

        var dto = knowledgeService.uploadAndProcess(file);

        assertThat(dto.status()).isEqualTo(Enums.DocumentStatus.FAILED);
        assertThat(dto.errorMessage()).contains("OpenAI timeout");
        InOrder ordered = inOrder(documentRepository, chunkVectorRepository);
        ordered.verify(documentRepository).flush();
        ordered.verify(chunkVectorRepository).insertChunk(eq(orgId), eq(docId), eq(0), eq(1), eq("Chunk one"), any());
        ordered.verify(chunkVectorRepository).deleteByDocumentId(orgId, docId);
    }

    @Test
    void blocksCrossTenantDocumentDelete() {
        UUID foreignDocId = UUID.randomUUID();
        when(documentRepository.findByIdAndOrganizationId(foreignDocId, orgId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> knowledgeService.deleteDocument(foreignDocId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
