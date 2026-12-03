package com.resolveai.ticket;

import com.resolveai.ai.AiPredictionDtos;
import com.resolveai.ai.AiServiceClient;
import com.resolveai.ai.MlPrediction;
import com.resolveai.ai.MlPredictionRepository;
import com.resolveai.common.Enums;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs non-blocking ML classification, sentiment, and rule-based priority triage for tickets.
 */
@Service
public class TicketAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(TicketAnalysisService.class);

    private final TicketRepository ticketRepository;
    private final MlPredictionRepository predictionRepository;
    private final AiServiceClient aiServiceClient;

    public TicketAnalysisService(
            TicketRepository ticketRepository,
            MlPredictionRepository predictionRepository,
            AiServiceClient aiServiceClient
    ) {
        this.ticketRepository = ticketRepository;
        this.predictionRepository = predictionRepository;
        this.aiServiceClient = aiServiceClient;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTicketCreated(TicketCreatedEvent event) {
        analyzeTicket(event.organizationId(), event.ticketId());
    }

    @Async
    public void triggerManualReanalysis(UUID organizationId, UUID ticketId) {
        analyzeTicket(organizationId, ticketId);
    }

    @Transactional
    public void analyzeTicket(UUID organizationId, UUID ticketId) {
        Ticket ticket = ticketRepository.findByIdAndOrganizationId(ticketId, organizationId).orElse(null);
        if (ticket == null) {
            log.warn("Skipping analysis: ticketId={} not found in orgId={}", ticketId, organizationId);
            return;
        }
        if (ticket.getAnalysisStatus() == Enums.AnalysisStatus.PROCESSING) {
            log.info("Skipping duplicate analysis run for ticketId={} already PROCESSING", ticketId);
            return;
        }

        ticket.setAnalysisStatus(Enums.AnalysisStatus.PROCESSING);
        ticket.setAnalysisError(null);
        ticketRepository.save(ticket);

        try {
            AiPredictionDtos.PredictResponse prediction = aiServiceClient.predict(
                    ticket.getTitle(),
                    ticket.getDescription()
            );

            Enums.Sentiment sentiment = parseSentiment(prediction.sentiment());
            Enums.Priority priority = parsePriority(prediction.predictedPriority());
            Enums.ReviewStatus reviewStatus = aiServiceClient.determineReviewStatus(prediction.categoryConfidence());

            MlPrediction record = new MlPrediction(
                    organizationId,
                    ticketId,
                    prediction.modelName(),
                    prediction.modelVersion(),
                    sentiment,
                    prediction.category(),
                    prediction.categoryConfidence(),
                    priority,
                    Enums.PredictionSource.RULE_BASED,
                    Map.of(
                            "category_source", "ML",
                            "priority_source", prediction.prioritySource(),
                            "priority_reasons", prediction.priorityReasons() != null ? prediction.priorityReasons() : List.of()
                    )
            );
            predictionRepository.save(record);

            ticket.setCategory(prediction.category());
            ticket.setPriority(priority);
            ticket.setReviewStatus(reviewStatus);
            ticket.setAnalysisStatus(Enums.AnalysisStatus.COMPLETED);
            ticket.setAnalysisError(null);
            ticketRepository.save(ticket);
        } catch (RuntimeException ex) {
            log.error("Ticket analysis failed for ticketId={}: {}", ticketId, ex.getMessage());
            ticket.setAnalysisStatus(Enums.AnalysisStatus.FAILED);
            ticket.setAnalysisError(truncateError(ex.getMessage()));
            ticketRepository.save(ticket);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void recoverStaleProcessingTicketsOnStartup() {
        try {
            Instant cutoff = Instant.now().minus(5, ChronoUnit.MINUTES);
            int recovered = ticketRepository.recoverStaleProcessingTickets(
                    cutoff,
                    "Analysis interrupted during service restart; retry analysis."
            );
            if (recovered > 0) {
                log.warn("Recovered {} stale PROCESSING tickets on startup", recovered);
            }
        } catch (Exception ex) {
            log.debug("Skipping startup stale-ticket recovery: {}", ex.getMessage());
        }
    }

    private static Enums.Sentiment parseSentiment(String value) {
        if (value == null) return Enums.Sentiment.NEUTRAL;
        try {
            return Enums.Sentiment.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Enums.Sentiment.NEUTRAL;
        }
    }

    private static Enums.Priority parsePriority(String value) {
        if (value == null) return Enums.Priority.MEDIUM;
        try {
            return Enums.Priority.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return Enums.Priority.MEDIUM;
        }
    }

    private static String truncateError(String message) {
        if (message == null || message.isBlank()) {
            return "ML analysis failed";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
