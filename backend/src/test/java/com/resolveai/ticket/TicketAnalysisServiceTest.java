package com.resolveai.ticket;

import com.resolveai.ai.AiPredictionDtos;
import com.resolveai.ai.AiServiceClient;
import com.resolveai.ai.AiServiceException;
import com.resolveai.ai.MlPrediction;
import com.resolveai.ai.MlPredictionRepository;
import com.resolveai.common.Enums;
import com.resolveai.customer.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketAnalysisServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private MlPredictionRepository predictionRepository;
    @Mock
    private AiServiceClient aiServiceClient;

    private TicketAnalysisService analysisService;
    private UUID orgId;
    private UUID ticketId;

    @BeforeEach
    void setUp() {
        analysisService = new TicketAnalysisService(ticketRepository, predictionRepository, aiServiceClient);
        orgId = UUID.randomUUID();
        ticketId = UUID.randomUUID();
    }

    @Test
    void completesAnalysisAndFlagsLowConfidenceNeedsReview() {
        Ticket ticket = new Ticket(orgId, new Customer(orgId, "Rohan", "rohan@example.com"), "Mixed", "Unclear issue");
        ticket.setId(ticketId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgId)).thenReturn(Optional.of(ticket));
        when(aiServiceClient.predict("Mixed", "Unclear issue")).thenReturn(
                new AiPredictionDtos.PredictResponse(
                        "Order",
                        new BigDecimal("0.4800"),
                        "NEUTRAL",
                        "MEDIUM",
                        "RULE_BASED",
                        List.of(),
                        "tfidf-logreg-ticket-classifier",
                        "v1.0.0"
                )
        );
        when(aiServiceClient.determineReviewStatus(new BigDecimal("0.4800"))).thenReturn(Enums.ReviewStatus.NEEDS_REVIEW);

        analysisService.analyzeTicket(orgId, ticketId);

        assertThat(ticket.getAnalysisStatus()).isEqualTo(Enums.AnalysisStatus.COMPLETED);
        assertThat(ticket.getReviewStatus()).isEqualTo(Enums.ReviewStatus.NEEDS_REVIEW);
        assertThat(ticket.getCategory()).isEqualTo("Order");
        verify(predictionRepository).save(any(MlPrediction.class));
    }

    @Test
    void marksFailedAndStoresErrorWhenAiServiceUnavailable() {
        Ticket ticket = new Ticket(orgId, new Customer(orgId, "Rohan", "rohan@example.com"), "Pay", "Deducted");
        ticket.setId(ticketId);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgId)).thenReturn(Optional.of(ticket));
        when(aiServiceClient.predict("Pay", "Deducted")).thenThrow(new AiServiceException("AI service timeout"));

        analysisService.analyzeTicket(orgId, ticketId);

        assertThat(ticket.getAnalysisStatus()).isEqualTo(Enums.AnalysisStatus.FAILED);
        assertThat(ticket.getAnalysisError()).contains("AI service timeout");
        verify(predictionRepository, never()).save(any());
    }

    @Test
    void skipsDuplicateExecutionWhenAlreadyProcessing() {
        Ticket ticket = new Ticket(orgId, new Customer(orgId, "Rohan", "rohan@example.com"), "Pay", "Deducted");
        ticket.setId(ticketId);
        ticket.setAnalysisStatus(Enums.AnalysisStatus.PROCESSING);

        when(ticketRepository.findByIdAndOrganizationId(ticketId, orgId)).thenReturn(Optional.of(ticket));

        analysisService.analyzeTicket(orgId, ticketId);

        verify(aiServiceClient, never()).predict(any(), any());
    }
}
