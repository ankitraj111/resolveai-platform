package com.resolveai.knowledge;

import com.resolveai.common.VectorSqlHelper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * JDBC/pgvector repository for storing and retrieving organization-scoped document chunk embeddings.
 */
@Repository
public class DocumentChunkVectorRepository {

    public record RetrievedChunk(
            UUID chunkId,
            UUID documentId,
            String documentName,
            Integer pageNumber,
            int chunkIndex,
            String content,
            double similarityScore
    ) {
    }

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public DocumentChunkVectorRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void insertChunk(
            UUID organizationId,
            UUID documentId,
            int chunkIndex,
            int pageNumber,
            String content,
            List<Double> embedding
    ) {
        String sql = """
                INSERT INTO document_chunks (organization_id, document_id, chunk_index, page_number, content, embedding)
                VALUES (:orgId, :docId, :chunkIndex, :pageNumber, :content, CAST(:embedding AS vector))
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("docId", documentId)
                .addValue("chunkIndex", chunkIndex)
                .addValue("pageNumber", pageNumber)
                .addValue("content", content)
                .addValue("embedding", VectorSqlHelper.toPgVectorLiteral(embedding));
        jdbcTemplate.update(sql, params);
    }

    public List<RetrievedChunk> findTopSimilarChunks(UUID organizationId, List<Double> queryEmbedding, int limit) {
        String sql = """
                SELECT dc.id AS chunk_id,
                       dc.document_id AS document_id,
                       d.filename AS document_name,
                       dc.page_number AS page_number,
                       dc.chunk_index AS chunk_index,
                       dc.content AS content,
                       1 - (dc.embedding <=> CAST(:queryVec AS vector)) AS similarity
                FROM document_chunks dc
                JOIN documents d ON d.id = dc.document_id
                WHERE dc.organization_id = :orgId
                  AND d.organization_id = :orgId
                  AND d.status = 'READY'
                ORDER BY dc.embedding <=> CAST(:queryVec AS vector)
                LIMIT :limit
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("queryVec", VectorSqlHelper.toPgVectorLiteral(queryEmbedding))
                .addValue("limit", Math.max(1, Math.min(limit, 10)));

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new RetrievedChunk(
                UUID.fromString(rs.getString("chunk_id")),
                UUID.fromString(rs.getString("document_id")),
                rs.getString("document_name"),
                (Integer) rs.getObject("page_number"),
                rs.getInt("chunk_index"),
                rs.getString("content"),
                rs.getDouble("similarity")
        ));
    }

    public void deleteByDocumentId(UUID organizationId, UUID documentId) {
        String sql = "DELETE FROM document_chunks WHERE organization_id = :orgId AND document_id = :docId";
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", organizationId)
                .addValue("docId", documentId);
        jdbcTemplate.update(sql, params);
    }
}
