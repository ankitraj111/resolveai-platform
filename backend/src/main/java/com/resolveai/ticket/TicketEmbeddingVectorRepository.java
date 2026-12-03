package com.resolveai.ticket;

import com.resolveai.common.VectorSqlHelper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * JDBC/pgvector repository for upserting ticket embeddings and finding org-scoped similar resolved tickets.
 */
@Repository
public class TicketEmbeddingVectorRepository {

    public record SimilarTicketMatch(
            UUID ticketId,
            String title,
            String resolutionNote,
            double similarityScore
    ) {
    }

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public TicketEmbeddingVectorRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void upsertEmbedding(UUID organizationId, UUID ticketId, List<Double> embedding, String modelName) {
        String sql = """
                INSERT INTO ticket_embeddings (organization_id, ticket_id, embedding, model_name)
                VALUES (:orgId, :ticketId, CAST(:embedding AS vector), :modelName)
                ON CONFLICT (ticket_id) DO UPDATE
                SET embedding = EXCLUDED.embedding,
                    model_name = EXCLUDED.model_name
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("ticketId", ticketId)
                .addValue("embedding", VectorSqlHelper.toPgVectorLiteral(embedding))
                .addValue("modelName", modelName);
        jdbcTemplate.update(sql, params);
    }

    public List<SimilarTicketMatch> findSimilarResolvedTickets(
            UUID organizationId,
            UUID excludeTicketId,
            List<Double> queryEmbedding,
            int limit
    ) {
        String sql = """
                SELECT t.id AS ticket_id,
                       t.title AS title,
                       t.resolution_note AS resolution_note,
                       1 - (te.embedding <=> CAST(:queryVec AS vector)) AS similarity
                FROM ticket_embeddings te
                JOIN tickets t ON t.id = te.ticket_id
                WHERE te.organization_id = :orgId
                  AND t.organization_id = :orgId
                  AND t.id <> :excludeTicketId
                  AND t.status IN ('RESOLVED', 'CLOSED')
                ORDER BY te.embedding <=> CAST(:queryVec AS vector)
                LIMIT :limit
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("excludeTicketId", excludeTicketId)
                .addValue("queryVec", VectorSqlHelper.toPgVectorLiteral(queryEmbedding))
                .addValue("limit", Math.max(1, Math.min(limit, 3)));

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new SimilarTicketMatch(
                UUID.fromString(rs.getString("ticket_id")),
                rs.getString("title"),
                rs.getString("resolution_note"),
                rs.getDouble("similarity")
        ));
    }
}
