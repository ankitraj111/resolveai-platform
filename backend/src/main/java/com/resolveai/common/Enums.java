package com.resolveai.common;

/**
 * Shared domain enums matching docs/api-documentation.md.
 */
public final class Enums {

    private Enums() {
    }

    public enum Role {
        ADMIN, AGENT, VIEWER
    }

    public enum TicketStatus {
        OPEN, IN_PROGRESS, WAITING_FOR_CUSTOMER, RESOLVED, CLOSED
    }

    public enum AnalysisStatus {
        PENDING, PROCESSING, COMPLETED, FAILED
    }

    public enum ReviewStatus {
        NOT_REQUIRED, NEEDS_REVIEW, REVIEWED
    }

    public enum Priority {
        LOW, MEDIUM, HIGH, URGENT
    }

    public enum Sentiment {
        POSITIVE, NEUTRAL, NEGATIVE
    }

    public enum PredictionSource {
        ML, RULE_BASED
    }

    public enum DocumentStatus {
        UPLOADED, PROCESSING, READY, FAILED
    }

    public enum GenerationStatus {
        DRAFT, APPROVED, REJECTED
    }
}
