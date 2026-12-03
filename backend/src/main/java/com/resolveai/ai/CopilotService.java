package com.resolveai.ai;

import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.knowledge.DocumentChunkVectorRepository;
import com.resolveai.knowledge.KnowledgeProperties;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.TenantContext;
import com.resolveai.ticket.Ticket;
import com.resolveai.ticket.TicketEmbeddingVectorRepository;
import com.resolveai.ticket.TicketRepository;
import com.resolveai.user.User;
import com.resolveai.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Orchestrates RAG response drafting, human review (approve/reject/feedback), and similar resolved tickets.
 * Never auto-sends replies to customers and always masks PII before external OpenAI calls.
 */
@Service
public class CopilotService {

    private static final Logger log = LoggerFactory.getLogger(CopilotService.class);

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final AiGenerationRepository generationRepository;
    private final AiFeedbackRepository feedbackRepository;
    private final DocumentChunkVectorRepository chunkVectorRepository;
    private final TicketEmbeddingVectorRepository ticketEmbeddingVectorRepository;
    private final PiiMaskingService piiMaskingService;
    private final PromptSafetyBuilder promptSafetyBuilder;
    private final OpenAiClient openAiClient;
    private final OpenAiProperties openAiProperties;
    private final KnowledgeProperties knowledgeProperties;
    private final AiQuotaService quotaService;
    private final AuditLogService auditLogService;

    public CopilotService(
            TicketRepository ticketRepository,
            UserRepository userRepository,
            AiGenerationRepository generationRepository,
            AiFeedbackRepository feedbackRepository,
            DocumentChunkVectorRepository chunkVectorRepository,
            TicketEmbeddingVectorRepository ticketEmbeddingVectorRepository,
            PiiMaskingService piiMaskingService,
            PromptSafetyBuilder promptSafetyBuilder,
            OpenAiClient openAiClient,
            OpenAiProperties openAiProperties,
            KnowledgeProperties knowledgeProperties,
            AiQuotaService quotaService,
            AuditLogService auditLogService
    ) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.generationRepository = generationRepository;
        this.feedbackRepository = feedbackRepository;
        this.chunkVectorRepository = chunkVectorRepository;
        this.ticketEmbeddingVectorRepository = ticketEmbeddingVectorRepository;
        this.piiMaskingService = piiMaskingService;
        this.promptSafetyBuilder = promptSafetyBuilder;
        this.openAiClient = openAiClient;
        this.openAiProperties = openAiProperties;
        this.knowledgeProperties = knowledgeProperties;
        this.quotaService = quotaService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public CopilotDtos.AiGenerationDto generateDraft(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID userId = TenantContext.requireUserId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        quotaService.enforceDailyQuota(orgId);

        String maskedQuery = piiMaskingService.mask(ticket.getTitle() + "\n" + ticket.getDescription());
        List<Double> queryVector = openAiClient.createEmbedding(maskedQuery);

        List<DocumentChunkVectorRepository.RetrievedChunk> retrieved =
                chunkVectorRepository.findTopSimilarChunks(orgId, queryVector, 5);

        List<PromptSafetyBuilder.RetrievedContextChunk> promptChunks = retrieved.stream()
                .map(c -> new PromptSafetyBuilder.RetrievedContextChunk(
                        c.documentName(),
                        c.pageNumber(),
                        c.chunkIndex(),
                        c.content(),
                        c.similarityScore()
                ))
                .toList();

        PromptSafetyBuilder.BuiltPrompt builtPrompt = promptSafetyBuilder.buildDraftPrompt(
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                promptChunks,
                knowledgeProperties.similarityThreshold()
        );

        OpenAiDtos.DraftGenerationResult result = openAiClient.generateDraft(
                builtPrompt.systemPrompt(),
                builtPrompt.userPrompt()
        );

        List<Map<String, Object>> citationsJson = retrieved.stream()
                .filter(c -> c.similarityScore() >= knowledgeProperties.similarityThreshold())
                .map(c -> Map.<String, Object>of(
                        "chunkId", c.chunkId().toString(),
                        "documentId", c.documentId().toString(),
                        "documentName", c.documentName(),
                        "pageNumber", c.pageNumber() != null ? c.pageNumber() : 0,
                        "chunkIndex", c.chunkIndex(),
                        "excerpt", excerptOf(c.content())
                ))
                .toList();

        Map<String, Object> tokenUsageJson = result.tokenUsage() != null
                ? Map.of(
                        "promptTokens", result.tokenUsage().promptTokens(),
                        "completionTokens", result.tokenUsage().completionTokens(),
                        "totalTokens", result.tokenUsage().totalTokens()
                )
                : Map.of();

        AiGeneration saved = generationRepository.save(new AiGeneration(
                orgId,
                ticketId,
                result.model(),
                builtPrompt.maskedInputSummary(),
                result.content(),
                citationsJson,
                tokenUsageJson
        ));

        auditLogService.record(orgId, userId, "AI_DRAFT_GENERATED", "AI_GENERATION", saved.getId(), Map.of());
        return toDto(saved, null);
    }

    @Transactional(readOnly = true)
    public List<CopilotDtos.AiGenerationDto> listGenerations(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        findTenantTicket(ticketId, orgId);
        return generationRepository.findAllByOrganizationIdAndTicketIdOrderByCreatedAtDesc(orgId, ticketId)
                .stream()
                .map(g -> toDto(g, resolveReviewerEmail(g.getReviewedBy())))
                .toList();
    }

    @Transactional
    public CopilotDtos.AiGenerationDto approveDraft(UUID generationId, CopilotDtos.ApproveDraftRequest request) {
        AuthenticatedUser principal = TenantContext.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
        AiGeneration gen = findTenantGeneration(generationId, principal.organizationId());

        if (request != null && request.editedResponse() != null && !request.editedResponse().isBlank()) {
            gen.setResponse(request.editedResponse().trim());
        }
        gen.setStatus(Enums.GenerationStatus.APPROVED);
        gen.setReviewedBy(principal.userId());
        gen.setReviewedAt(Instant.now());
        generationRepository.save(gen);

        auditLogService.record(
                principal.organizationId(),
                principal.userId(),
                "AI_DRAFT_APPROVED",
                "AI_GENERATION",
                gen.getId(),
                Map.of("ticketId", gen.getTicketId().toString())
        );
        return toDto(gen, principal.email());
    }

    @Transactional
    public CopilotDtos.AiGenerationDto rejectDraft(UUID generationId, CopilotDtos.RejectDraftRequest request) {
        AuthenticatedUser principal = TenantContext.getCurrentUser()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
        AiGeneration gen = findTenantGeneration(generationId, principal.organizationId());

        gen.setStatus(Enums.GenerationStatus.REJECTED);
        gen.setReviewedBy(principal.userId());
        gen.setReviewedAt(Instant.now());
        generationRepository.save(gen);

        String reason = request != null && request.reason() != null ? request.reason().trim() : "";
        auditLogService.record(
                principal.organizationId(),
                principal.userId(),
                "AI_DRAFT_REJECTED",
                "AI_GENERATION",
                gen.getId(),
                Map.of("ticketId", gen.getTicketId().toString(), "reason", reason)
        );
        return toDto(gen, principal.email());
    }

    @Transactional
    public void submitFeedback(UUID generationId, CopilotDtos.FeedbackRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        UUID userId = TenantContext.requireUserId();
        AiGeneration gen = findTenantGeneration(generationId, orgId);

        feedbackRepository.save(new AiFeedback(
                orgId,
                gen.getTicketId(),
                gen.getId(),
                userId,
                gen.getResponse(),
                request.editedResponse(),
                request.rating(),
                request.feedbackText()
        ));
    }

    @Transactional
    public List<TicketEmbeddingVectorRepository.SimilarTicketMatch> findSimilarResolvedTickets(UUID ticketId) {
        UUID orgId = TenantContext.requireOrganizationId();
        Ticket ticket = findTenantTicket(ticketId, orgId);

        if (openAiProperties.apiKey() == null || openAiProperties.apiKey().isBlank()) {
            return List.of();
        }
        try {
            String maskedText = piiMaskingService.mask(ticket.getTitle() + "\n" + ticket.getDescription());
            List<Double> vector = openAiClient.createEmbedding(maskedText);
            ticketEmbeddingVectorRepository.upsertEmbedding(orgId, ticketId, vector, openAiProperties.embeddingModel());
            return ticketEmbeddingVectorRepository.findSimilarResolvedTickets(orgId, ticketId, vector, 3);
        } catch (RuntimeException ex) {
            log.warn("Similar ticket retrieval unavailable for ticketId={}: {}", ticketId, ex.getMessage());
            return List.of();
        }
    }

    private Ticket findTenantTicket(UUID ticketId, UUID orgId) {
        return ticketRepository.findByIdAndOrganizationId(ticketId, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Ticket not found"));
    }

    private AiGeneration findTenantGeneration(UUID generationId, UUID orgId) {
        return generationRepository.findByIdAndOrganizationId(generationId, orgId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "GENERATION_NOT_FOUND", "AI draft not found"));
    }

    private String resolveReviewerEmail(UUID userId) {
        if (userId == null) return null;
        return userRepository.findById(userId).map(User::getEmail).orElse(null);
    }

    private static CopilotDtos.AiGenerationDto toDto(AiGeneration g, String reviewerEmail) {
        List<CopilotDtos.AiCitationDto> citations = g.getSourceChunkIds() == null
                ? List.of()
                : g.getSourceChunkIds().stream()
                .map(m -> new CopilotDtos.AiCitationDto(
                        String.valueOf(m.getOrDefault("chunkId", "")),
                        String.valueOf(m.getOrDefault("documentId", "")),
                        String.valueOf(m.getOrDefault("documentName", "")),
                        m.get("pageNumber") instanceof Number n && n.intValue() > 0 ? n.intValue() : null,
                        m.get("chunkIndex") instanceof Number n ? n.intValue() : 0,
                        String.valueOf(m.getOrDefault("excerpt", ""))
                ))
                .toList();

        return new CopilotDtos.AiGenerationDto(
                g.getId(),
                g.getModelName(),
                g.getResponse(),
                g.getStatus(),
                citations,
                reviewerEmail,
                g.getReviewedAt(),
                g.getCreatedAt()
        );
    }

    private static String excerptOf(String content) {
        if (content == null) return "";
        return content.length() > 180 ? content.substring(0, 180) + "..." : content;
    }
}
