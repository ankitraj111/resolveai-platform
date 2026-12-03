package com.resolveai.ai;

import com.resolveai.audit.AuditLogService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.customer.Customer;
import com.resolveai.knowledge.DocumentChunkVectorRepository;
import com.resolveai.knowledge.KnowledgeProperties;
import com.resolveai.organization.Organization;
import com.resolveai.organization.OrganizationRepository;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.TenantContext;
import com.resolveai.ticket.Ticket;
import com.resolveai.ticket.TicketEmbeddingVectorRepository;
import com.resolveai.ticket.TicketRepository;
import com.resolveai.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CopilotServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AiGenerationRepository generationRepository;
    @Mock
    private AiFeedbackRepository feedbackRepository;
    @Mock
    private DocumentChunkVectorRepository chunkVectorRepository;
    @Mock
    private TicketEmbeddingVectorRepository ticketEmbeddingVectorRepository;
    @Mock
    private OpenAiClient openAiClient;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private AuditLogService auditLogService;

    private CopilotService copilotService;
    private UUID orgId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        orgId = UUID.randomUUID();
        userId = UUID.randomUUID();
        TenantContext.set(new AuthenticatedUser(userId, orgId, "agent@acme.com", Enums.Role.AGENT));

        PiiMaskingService maskingService = new PiiMaskingService();
        PromptSafetyBuilder promptSafetyBuilder = new PromptSafetyBuilder(maskingService);
        OpenAiProperties openAiProps = new OpenAiProperties(
                "https://api.openai.com", "sk-test", "gpt-4o-mini", "text-embedding-3-small", 3, 5000, 1, 0L
        );
        KnowledgeProperties knowledgeProps = new KnowledgeProperties(10_485_760L, 50, 800, 150, 0.45);
        AiQuotaService quotaService = new AiQuotaService(organizationRepository, generationRepository);

        copilotService = new CopilotService(
                ticketRepository,
                userRepository,
                generationRepository,
                feedbackRepository,
                chunkVectorRepository,
                ticketEmbeddingVectorRepository,
                maskingService,
                promptSafetyBuilder,
                openAiClient,
                openAiProps,
                knowledgeProps,
                quotaService,
                auditLogService
        );
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void blocksGenerationWhenDailyQuotaReached() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(orgId, new Customer(orgId, "Priya", "priya@example.com"), "Pay", "Issue");
        ticket.setId(ticketId);
        Organization demoOrg = new Organization("Demo Org", "DEMO", 20);
        demoOrg.setId(orgId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgId)).thenReturn(Optional.of(ticket));
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(demoOrg));
        when(generationRepository.countByOrganizationIdAndCreatedAtGreaterThanEqual(eq(orgId), any())).thenReturn(20L);

        assertThatThrownBy(() -> copilotService.generateDraft(ticketId))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        verify(openAiClient, never()).createEmbedding(any());
    }

    @Test
    void generatesMaskedDraftWithCitationsAndAudits() {
        UUID ticketId = UUID.randomUUID();
        Ticket ticket = new Ticket(
                orgId,
                new Customer(orgId, "Priya", "priya@example.com"),
                "Duplicate payment",
                "Charged twice; contact priya@example.com or 9876543210."
        );
        ticket.setId(ticketId);
        ticket.setCategory("Payment");

        Organization org = new Organization("Acme", "FREE", 100);
        org.setId(orgId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgId)).thenReturn(Optional.of(ticket));
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));
        when(generationRepository.countByOrganizationIdAndCreatedAtGreaterThanEqual(eq(orgId), any())).thenReturn(2L);
        when(openAiClient.createEmbedding(any())).thenReturn(List.of(0.1, 0.2, 0.3));
        when(chunkVectorRepository.findTopSimilarChunks(eq(orgId), any(), eq(5))).thenReturn(List.of(
                new DocumentChunkVectorRepository.RetrievedChunk(
                        UUID.randomUUID(), UUID.randomUUID(), "policy.pdf", 2, 1, "Pending holds reverse in 3-5 days.", 0.85
                )
        ));
        when(openAiClient.generateDraft(any(), any())).thenReturn(
                new OpenAiDtos.DraftGenerationResult(
                        "gpt-4o-mini",
                        "We are verifying your gateway transaction.",
                        new OpenAiDtos.TokenUsage(100, 20, 120)
                )
        );
        when(generationRepository.save(any(AiGeneration.class))).thenAnswer(inv -> {
            AiGeneration g = inv.getArgument(0);
            g.setId(UUID.randomUUID());
            return g;
        });

        var dto = copilotService.generateDraft(ticketId);

        assertThat(dto.status()).isEqualTo(Enums.GenerationStatus.DRAFT);
        assertThat(dto.citations()).hasSize(1);
        assertThat(dto.citations().get(0).documentName()).isEqualTo("policy.pdf");

        ArgumentCaptor<AiGeneration> captor = ArgumentCaptor.forClass(AiGeneration.class);
        verify(generationRepository).save(captor.capture());
        assertThat(captor.getValue().getMaskedInput())
                .contains("[EMAIL]")
                .contains("[PHONE]")
                .doesNotContain("priya@example.com")
                .doesNotContain("9876543210");
    }

    @Test
    void approveAndRejectUpdateStatusAndBlockCrossTenantDraft() {
        UUID genId = UUID.randomUUID();
        AiGeneration draft = new AiGeneration(orgId, UUID.randomUUID(), "gpt-4o-mini", "masked", "Original", List.of(), null);
        draft.setId(genId);

        when(generationRepository.findByIdAndOrganizationId(genId, orgId)).thenReturn(Optional.of(draft));

        var approved = copilotService.approveDraft(genId, new CopilotDtos.ApproveDraftRequest("Edited reply."));
        assertThat(approved.status()).isEqualTo(Enums.GenerationStatus.APPROVED);
        assertThat(approved.response()).isEqualTo("Edited reply.");
        assertThat(approved.reviewedByEmail()).isEqualTo("agent@acme.com");
        verify(auditLogService).record(eq(orgId), eq(userId), eq("AI_DRAFT_APPROVED"), eq("AI_GENERATION"), eq(genId), any());

        UUID foreignGenId = UUID.randomUUID();
        when(generationRepository.findByIdAndOrganizationId(foreignGenId, orgId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> copilotService.rejectDraft(foreignGenId, null))
                .isInstanceOf(ApiException.class)
                .extracting(ex -> ((ApiException) ex).getStatus())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
