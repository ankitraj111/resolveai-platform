package com.resolveai;

import com.resolveai.ai.AiServiceClient;
import com.resolveai.ai.OpenAiClient;
import com.resolveai.auth.AuthDtos;
import com.resolveai.auth.AuthService;
import com.resolveai.common.ApiException;
import com.resolveai.common.Enums;
import com.resolveai.knowledge.DocumentChunkVectorRepository;
import com.resolveai.knowledge.KnowledgeDocument;
import com.resolveai.knowledge.KnowledgeDocumentRepository;
import com.resolveai.security.AuthenticatedUser;
import com.resolveai.security.TenantContext;
import com.resolveai.ticket.TicketDtos;
import com.resolveai.ticket.TicketService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end PostgreSQL + pgvector integration test executing Flyway V1__init.sql,
 * JPA Specifications, tenant isolation, ticket messaging, and 1536-dim cosine search.
 * Automatically skipped when Docker is unavailable locally, and executed in CI.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresPgvectorIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres")
    );

    @DynamicPropertySource
    static void registerProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private AuthService authService;

    @Autowired
    private TicketService ticketService;

    @Autowired
    private KnowledgeDocumentRepository documentRepository;

    @Autowired
    private DocumentChunkVectorRepository chunkVectorRepository;

    @MockBean
    private AiServiceClient aiServiceClient;

    @MockBean
    private OpenAiClient openAiClient;

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void enforcesTenantIsolationSearchSpecificationsMessagesAndPgvectorSimilarity() {
        AuthDtos.AuthResponse orgA = authService.register(new AuthDtos.RegisterRequest(
                "Alpha Corp", "Alice Admin", "alice.pg@alpha.test", "StrongPass@123"
        ), "127.0.0.1");
        AuthDtos.AuthResponse orgB = authService.register(new AuthDtos.RegisterRequest(
                "Beta Corp", "Bob Admin", "bob.pg@beta.test", "StrongPass@123"
        ), "127.0.0.1");

        // Org A creates ticket, queries with nullable & search filters, and posts an agent message
        setTenant(orgA);
        var ticketA = ticketService.createTicket(new TicketDtos.CreateTicketRequest(
                "Duplicate invoice charge",
                "Charged twice on monthly billing cycle.",
                "Customer One",
                "c1@alpha.test"
        ));

        var unfiltered = ticketService.listTickets(0, 10, null, null, null, null);
        assertThat(unfiltered.totalElements()).isEqualTo(1);

        var searchMatched = ticketService.listTickets(0, 10, Enums.TicketStatus.OPEN, Enums.Priority.MEDIUM, null, "duplicate");
        assertThat(searchMatched.totalElements()).isEqualTo(1);

        ticketService.addMessage(ticketA.id(), new TicketDtos.CreateMessageRequest("Investigating payment logs.", "INTERNAL_NOTE"));
        var messages = ticketService.listMessages(ticketA.id());
        assertThat(messages).hasSize(2);
        assertThat(messages.get(1).senderType()).isEqualTo("INTERNAL_NOTE");

        // Store 1536-dim pgvector chunk scoped to Org A
        UUID orgAId = orgA.user().organizationId();
        KnowledgeDocument docA = new KnowledgeDocument(orgAId, "alpha-policy.pdf", orgAId + "/alpha-policy.pdf");
        docA.setStatus(Enums.DocumentStatus.READY);
        docA = documentRepository.saveAndFlush(docA);

        List<Double> unitVec = Collections.nCopies(1536, 0.02);
        chunkVectorRepository.insertChunk(orgAId, docA.getId(), 0, 1, "Refunds require gateway confirmation.", unitVec);
        var hitsA = chunkVectorRepository.findTopSimilarChunks(orgAId, unitVec, 3);
        assertThat(hitsA).hasSize(1);
        assertThat(hitsA.get(0).documentName()).isEqualTo("alpha-policy.pdf");

        // Org B must NOT see Org A's tickets, chunks, or messages
        setTenant(orgB);
        assertThat(ticketService.listTickets(0, 10, null, null, null, null).totalElements()).isZero();
        assertThat(chunkVectorRepository.findTopSimilarChunks(orgB.user().organizationId(), unitVec, 3)).isEmpty();
        assertThatThrownBy(() -> ticketService.getTicket(ticketA.id()))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> ticketService.listMessages(ticketA.id()))
                .isInstanceOf(ApiException.class);
    }

    private static void setTenant(AuthDtos.AuthResponse auth) {
        TenantContext.set(new AuthenticatedUser(
                auth.user().userId(),
                auth.user().organizationId(),
                auth.user().email(),
                auth.user().role()
        ));
    }
}
