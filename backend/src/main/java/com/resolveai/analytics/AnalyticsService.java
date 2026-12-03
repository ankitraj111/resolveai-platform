package com.resolveai.analytics;

import com.resolveai.security.TenantContext;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Computes real, database-backed ticket and sentiment analytics strictly scoped by {@code organizationId}.
 */
@Service
public class AnalyticsService {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AnalyticsService(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.AnalyticsOverview getOverview() {
        UUID orgId = TenantContext.requireOrganizationId();
        var params = new MapSqlParameterSource("orgId", orgId);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        jdbcTemplate.query(
                "SELECT status, COUNT(*) AS cnt FROM tickets WHERE organization_id = :orgId GROUP BY status",
                params,
                rs -> {
                    byStatus.put(rs.getString("status"), rs.getLong("cnt"));
                }
        );

        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long open = byStatus.getOrDefault("OPEN", 0L)
                + byStatus.getOrDefault("IN_PROGRESS", 0L)
                + byStatus.getOrDefault("WAITING_FOR_CUSTOMER", 0L);
        long resolved = byStatus.getOrDefault("RESOLVED", 0L)
                + byStatus.getOrDefault("CLOSED", 0L);

        Long needsReview = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tickets WHERE organization_id = :orgId AND review_status = 'NEEDS_REVIEW'",
                params,
                Long.class
        );

        Map<String, Long> bySentiment = new LinkedHashMap<>();
        jdbcTemplate.query(
                """
                SELECT DISTINCT ON (ticket_id) sentiment
                FROM ml_predictions
                WHERE organization_id = :orgId AND sentiment IS NOT NULL
                ORDER BY ticket_id, created_at DESC
                """,
                params,
                rs -> {
                    String s = rs.getString("sentiment");
                    bySentiment.merge(s, 1L, Long::sum);
                }
        );

        return new AnalyticsDtos.AnalyticsOverview(
                total,
                open,
                resolved,
                needsReview != null ? needsReview : 0L,
                byStatus,
                bySentiment
        );
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.CategoryMetric> getByCategory() {
        UUID orgId = TenantContext.requireOrganizationId();
        return jdbcTemplate.query(
                """
                SELECT COALESCE(category, 'Unassigned') AS category, COUNT(*) AS cnt
                FROM tickets
                WHERE organization_id = :orgId
                GROUP BY COALESCE(category, 'Unassigned')
                ORDER BY cnt DESC
                """,
                new MapSqlParameterSource("orgId", orgId),
                (rs, rowNum) -> new AnalyticsDtos.CategoryMetric(
                        rs.getString("category"),
                        rs.getLong("cnt")
                )
        );
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.PriorityMetric> getByPriority() {
        UUID orgId = TenantContext.requireOrganizationId();
        return jdbcTemplate.query(
                """
                SELECT priority, COUNT(*) AS cnt
                FROM tickets
                WHERE organization_id = :orgId
                GROUP BY priority
                ORDER BY cnt DESC
                """,
                new MapSqlParameterSource("orgId", orgId),
                (rs, rowNum) -> new AnalyticsDtos.PriorityMetric(
                        rs.getString("priority"),
                        rs.getLong("cnt")
                )
        );
    }
}
