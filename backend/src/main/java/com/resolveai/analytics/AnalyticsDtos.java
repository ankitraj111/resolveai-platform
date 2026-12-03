package com.resolveai.analytics;

import java.util.Map;

/**
 * Response DTOs for organization-scoped dashboard analytics endpoints.
 */
public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record AnalyticsOverview(
            long totalTickets,
            long openTickets,
            long resolvedTickets,
            long needsReviewTickets,
            Map<String, Long> byStatus,
            Map<String, Long> bySentiment
    ) {
    }

    public record CategoryMetric(
            String category,
            long count
    ) {
    }

    public record PriorityMetric(
            String priority,
            long count
    ) {
    }
}
