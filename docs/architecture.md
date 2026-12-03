# ResolveAI — System Architecture

## 1. High-Level Topology

```text
+-----------------------+        HTTPS / REST (JWT)        +-----------------------------+
|   React + TypeScript  | <------------------------------> |   Spring Boot 3 (Java 21)   |
|   (Vite + Tailwind)   |                                  |   Core API & Orchestrator   |
+-----------------------+                                  +--------------+--------------+
                                                                          |
                                             +----------------------------+----------------------------+
                                             |                            |                            |
                                             v                            v                            v
                                 +-----------------------+    +-----------------------+    +-----------------------+
                                 | PostgreSQL + pgvector |    |  Python FastAPI ML    |    |      OpenAI API       |
                                 |  (Single Data Owner:  |    | (Stateless Inference: |    |  (PII-Masked Text ->  |
                                 |   Spring + Flyway)    |    |  Category, Sentiment, |    |   Embeddings & Draft) |
                                 +-----------------------+    |  Priority Baseline)   |    +-----------------------+
                                                              +-----------------------+
```

## 2. Service Ownership (Zero-Duplication Boundary)

| Service | Owns | Does NOT Touch |
|---|---|---|
| `frontend/` | UI screens, client form state, JWT attachment, AI draft edit/approve/reject controls | Direct DB access, business authorization rules, OpenAI API keys |
| `backend/` | Auth/JWT, RBAC, tenant isolation (`organization_id`), Flyway migrations, User management (`user/`), Ticket CRUD, PDF upload/chunking via `FileStorageService` (`storage/` locally, S3-ready interface), PII masking, OpenAI API calls, pgvector similarity queries, `@Async` orchestration, audit logs | ML training or scikit-learn inference |
| `ai-service/` | Stateless ML inference (`/api/v1/predict`): category + confidence, lightweight sentiment, transparent rule-based priority | PostgreSQL, JWT/auth, OpenAI API, ticket state |

## 3. Async Ticket Analysis Lifecycle

1. Agent/customer creates ticket via `POST /api/tickets`.
2. Spring Boot persists the ticket with `analysis_status = PENDING` and returns `201 Created` immediately.
3. Spring `@Async` task picks up the ticket:
   - Marks `analysis_status = PROCESSING`.
   - Calls `ai-service` (`POST /api/v1/predict`) with configured timeout and bounded retries (max 2–3 with backoff).
   - Stores `ml_predictions` row (with `source = ML` for category/sentiment and `source = RULE_BASED` for priority).
   - Sets `review_status = NEEDS_REVIEW` if `category_confidence < 0.60`.
   - Generates ticket embedding (Week 3 / P1) after PII masking and stores in `ticket_embeddings`.
   - Updates `analysis_status = COMPLETED` (or `FAILED` with `analysis_error` reason).
4. Manual `POST /api/tickets/{id}/analyze` allows idempotent re-runs.
5. On application startup, any stale `PROCESSING` rows older than a safe threshold are reset to `FAILED` (with a retryable message) so tickets never stay stuck permanently.

## 4. Docker Compose Topology (`infrastructure/docker-compose.yml`)

- `resolveai-postgres`: `pgvector/pgvector:pg16` on `5432` (with persistent volume + `init-pgvector.sql`)
- `resolveai-ai-service`: Python FastAPI on `8000`
- `resolveai-backend`: Spring Boot 3 on `8080` (depends on `postgres` healthy & `ai-service` healthy)
- `resolveai-frontend`: React production build served via Nginx on `3000` -> `80`
