# ResolveAI — Database Schema Design

All schema changes are managed exclusively by **Flyway migrations** under `backend/src/main/resources/db/migration/` (Hibernate `ddl-auto: validate` in production).
Every table uses **UUID primary keys** (`gen_random_uuid()`), explicit foreign keys, and UTC timestamps (`TIMESTAMPTZ`).

## 1. Core & Multi-Tenant Tables

1. **`organizations`**: `id`, `name`, `plan`, `daily_ai_quota`, `created_at`
2. **`users`**: `id`, `email` (UNIQUE), `password_hash`, `full_name`, `created_at`
3. **`memberships`**: `id`, `organization_id` (FK), `user_id` (FK), `role` (`ADMIN`, `AGENT`, `VIEWER`), `created_at`
   - Constraint: `UNIQUE (organization_id, user_id)`
4. **`customers`**: `id`, `organization_id` (FK), `name`, `email`, `created_at`

## 2. Ticketing & Predictions

5. **`tickets`**:
   - `id`, `organization_id` (FK), `customer_id` (FK), `assigned_user_id` (FK nullable)
   - `title`, `description`, `category`, `priority`, `status`, `review_status`, `analysis_status`
   - `analysis_error` (nullable text when `FAILED`), `resolution_note` (nullable text), `resolved_at` (`TIMESTAMPTZ` nullable)
   - `created_at`, `updated_at`
   - Indexes: `(organization_id, status)`, `(organization_id, created_at DESC)`
6. **`messages`**:
   - `id`, `organization_id` (FK), `ticket_id` (FK ON DELETE CASCADE), `sender_id` (nullable), `sender_type` (`CUSTOMER`, `AGENT`, `SYSTEM`), `content`, `created_at`
7. **`ml_predictions`**:
   - `id`, `organization_id` (FK), `ticket_id` (FK ON DELETE CASCADE), `model_name`, `model_version`, `sentiment`, `category`, `category_confidence` (`NUMERIC(5,4)`), `predicted_priority`, `source` (`ML`, `RULE_BASED`), `metadata` (`JSONB`), `created_at`
8. **`ticket_embeddings`**:
   - `id`, `organization_id` (FK), `ticket_id` (FK UNIQUE ON DELETE CASCADE), `embedding` (`VECTOR(1536)`), `model_name`, `created_at`
   - Vector Index: HNSW (`vector_cosine_ops`) filtered by `organization_id` in queries

## 3. Knowledge Base, RAG & Governance

9. **`documents`**:
   - `id`, `organization_id` (FK), `filename`, `storage_path`, `status` (`UPLOADED`, `PROCESSING`, `READY`, `FAILED`), `error_message`, `page_count`, `created_at`
10. **`document_chunks`**:
    - `id`, `organization_id` (FK), `document_id` (FK ON DELETE CASCADE), `chunk_index`, `page_number`, `content`, `embedding` (`VECTOR(1536)`), `metadata` (`JSONB`), `created_at`
    - Vector Index: HNSW (`vector_cosine_ops`)
11. **`ai_generations`**:
    - `id`, `organization_id` (FK), `ticket_id` (FK ON DELETE CASCADE), `model_name`, `masked_input` (no raw PII), `response`, `status` (`DRAFT`, `APPROVED`, `REJECTED`), `source_chunk_ids` (`UUID[]` or `JSONB`), `token_usage` (`JSONB`), `reviewed_by` (FK nullable), `reviewed_at`, `created_at`
12. **`ai_feedback`**:
    - `id`, `organization_id` (FK), `ticket_id` (FK ON DELETE CASCADE), `generation_id` (FK ON DELETE CASCADE), `user_id` (FK), `original_response`, `edited_response`, `rating`, `feedback_text`, `created_at`
13. **`audit_logs`**:
    - `id`, `organization_id` (FK), `user_id` (FK nullable), `action`, `resource_type`, `resource_id`, `details` (`JSONB`), `ip_address`, `created_at`

## 4. Embedding Dimension Policy
OpenAI `text-embedding-3-small` outputs **1536** dimensions by default. Both `ticket_embeddings.embedding` and `document_chunks.embedding` use `VECTOR(1536)` so storage, retrieval, and Spring configuration never drift.
