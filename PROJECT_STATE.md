# PROJECT_STATE.md — ResolveAI Live Progress

**Last Updated:** 2026-12-03
**Current Phase:** Week 1 — Security, JWT, TenantContext & Auth Frontend Complete (Awaiting Postgres/Docker for JPA + Flyway Execution)

## Completed
- **Day 1 — Monorepo, Docs & Docker Setup:**
  - Monorepo structure, governance docs, Dockerfiles, `docker-compose.yml`, `init-pgvector.sql`, `.env` (gitignored), pushed to GitHub `main`.
- **Day 2 — All 3 Service Skeletons Verified:**
  - `frontend/` (React + TS + Vite + Tailwind + Vitest + RTL)
  - `ai-service/` (FastAPI + Pydantic Settings + Pytest `1/1` passed)
  - `backend/` (Java 21 + Spring Boot 3.3.6 + Maven Wrapper)
- **Day 3 (Schema SQL) & Day 4 (Security + Auth UI Core):**
  - `backend/src/main/resources/db/migration/V1__init.sql` created (13 tables, `VECTOR(1536)`, HNSW indexes).
  - **Backend Security & JWT:** `JwtProperties`, `JwtService`, `AuthenticatedUser`, `TenantContext`, `JwtAuthenticationFilter`, `RestAuthenticationEntryPoint`, `RestAccessDeniedHandler`, bounded `LoginRateLimiter` (evicts expired keys), filter-level `CorsConfig` (`CorsConfigurationSource`), `SecurityConfig`, `AuthController` (`/api/auth/me`).
  - **Backend Tests:** `11/11` passed via `./mvnw -B test` (`JwtServiceTest`, `LoginRateLimiterTest` including eviction test, `ResolveAiApplicationTests`).
  - **Frontend Auth & SaaS Shell:** `authApi`, `AuthContext`, `ProtectedRoute`, `AppLayout`, `LoginPage`, `RegisterPage`, `SectionShell`, shared `extractApiErrorMessage` (`errorUtils.ts`), clean React Router v7 future flags (`npm test` `4/4` passed with zero warnings, `npm run build` clean).
  - **Audit & Optimization Pass:** Eliminated frontend error/session duplication, added composite filter indexes in `V1__init.sql`, added container JVM RAM flags (`MaxRAMPercentage=70.0`, `UseSerialGC`) in `backend/Dockerfile`, and dynamic `$PORT` binding in `ai-service/Dockerfile`. Added mandatory Pre-Work Audit rule to `AGENTS.md`.
- **Week 2 — AI/ML Classification, Sentiment, Priority & FastAPI Inference:**
  - **Dataset & Mapping:** Inspected `bitext/Bitext-customer-support-llm-chatbot-training-dataset` (`cdla-sharing-1.0`, 26,872 raw -> 24,274 deduplicated rows); documented explicit 7-category mapping and synthetic/Technical-Support/Hinglish limitations in `docs/ml-label-mapping.md`.
  - **Baseline Model (`ticket_classifier_v1.joblib`, 285 KB):** Stratified 70/15/15 split (`random_state=42`), TF-IDF (1-2 grams) + Logistic Regression (`class_weight="balanced"`). Observed test metrics (`3,642` rows): accuracy `0.9975`, macro precision `0.9971`, macro recall `0.9977`, macro F1 `0.9974` (`ml/evaluation/metrics_v1.json`).
  - **Inference Service (`ai-service/`):** Shared `clean_text` (`text_utils.py`), `TicketClassifierService`, lightweight `sentiment.py`, regex-backed rule-based `priority.py` (`source=RULE_BASED`), `POST /api/v1/predict`, updated `GET /health` (`model_loaded=true`).
  - **AI Service Tests:** `5/5` passed via `.venv/bin/pytest -v` (with 2-token negation window in `sentiment.py`).
- **Frontend Complete SaaS UI (`frontend/`):**
  - **401 Token Cleanup:** Added response interceptor in `api/client.ts` to clear expired/invalid tokens outside auth endpoints.
  - **All 7 Core Screens Implemented:** `LoginPage`, `RegisterPage`, `DashboardPage` (overview + category/priority/status/sentiment distributions), `TicketsPage` (search, filters, pagination, `CreateTicketModal`), `TicketDetailPage` (`AiCopilotPanel`, ML triage, `NEEDS_REVIEW` alert, similar resolved tickets), `KnowledgeBasePage` (PDF upload validation + delete), `SettingsPage` (org profile, AI daily quota, members). All authenticated routes code-split via `React.lazy`.
  - **Frontend Tests:** `10/10` passed with zero warnings (`App.test.tsx` 4, `Tickets.test.tsx` 3, `Pages.test.tsx` 3) + Vite build clean.
- **Backend AI Integration, Knowledge Pipeline & PII Masking (`backend/ai/`, `backend/knowledge/`):**
  - **`PiiMaskingService`:** Reusable regex masker (`[EMAIL]`, `[CARD]`, `[PHONE]` with Indian `+91`/`0` formats, card-before-phone precedence, original text untouched, regex limitations documented) — `5/5` unit tests passed (`PiiMaskingServiceTest`).
  - **`AiServiceClient` + `AiServiceProperties`:** `RestClient` with explicit connect/read timeouts, bounded transient retries (`5xx`/network only, fail-fast on `4xx`), and `< 0.60 -> NEEDS_REVIEW` confidence evaluator — `4/4` tests passed (`AiServiceClientTest`).
  - **`PromptSafetyBuilder`:** Combines `PiiMaskingService` with prompt-injection delimiters (`<<<UNTRUSTED_CUSTOMER_TICKET>>>`, `<<<UNTRUSTED_KNOWLEDGE_CONTEXT>>>`), similarity-threshold filtering (`INSUFFICIENT_CONTEXT` fallback), and `maskedInputSummary` — `2/2` tests passed (`PromptSafetyBuilderTest`).
  - **Knowledge Ingestion Pipeline:** `LocalFileStorageService` (filename sanitization, stream-level 10 MB cap, path-traversal protection), `PdfTextExtractor` (Apache PDFBox 3.0.3, 50-page limit, page-by-page extraction), `TextChunker` (overlapping chunks) — `4/4` tests passed (`KnowledgePipelineTest`).
  - **Shared HTTP Resilience (`common/OutboundHttpSupport`):** Extracted shared timeout & transient-retry executor reused by both `AiServiceClient` and `OpenAiClient` (zero duplicate HTTP retry logic).
  - **`OpenAiClient` (`backend/ai/`):** Server-side OpenAI `/v1/embeddings` (`text-embedding-3-small`, 1536-dim validation) and `/v1/chat/completions` (`gpt-4o-mini`, token usage capture, fail-fast on missing key or `4xx`, retry on `5xx`) — `6/6` tests passed (`OpenAiClientTest`).
  - **Demo & Portfolio Docs:** `docs/demo/resolveai-support-policy.pdf` (verified against `PdfTextExtractor` + `TextChunker`), `backend/src/main/resources/db/seed/demo_seed.sql` (idempotent seed SQL with real BCrypt hashes & low-confidence `NEEDS_REVIEW` demo record), and updated `README.md` with actual ML evaluation numbers and honest status.
- **Day 4 — Auth, User, Organization & Multi-Tenant JPA Foundation (`backend/`):**
  - Added `spring-boot-starter-data-jpa`, `flyway-core`, `flyway-database-postgresql`, `postgresql` to `backend/pom.xml`, configured `ddl-auto: validate` + `open-in-view: false` in `application.yml`.
  - Implemented JPA entities & repositories matching `V1__init.sql`: `User`/`UserRepository`, `Organization`/`OrganizationRepository`, `Membership`/`MembershipRepository`, `AuditLog`/`AuditLogRepository`/`AuditLogService`, plus domain `ApiException` handling (`404`/`409`/`401`/`429`).
  - Implemented `AuthService` (BCrypt hashing, transactional org+user+ADMIN membership creation, `409` duplicate email, `401` bad credentials, `429` rate limiting, audit logging), `AuthController` (`/register`, `/login`, `/me`), and tenant-scoped `OrganizationController` (`/current`, `/members`).
- **Day 5 & Async ML Integration — Ticket Management, Tenant Isolation & Analysis Pipeline (`backend/`):**
  - Implemented JPA entities & repositories matching `V1__init.sql`: `Customer`/`CustomerRepository`, `Ticket`/`TicketRepository` (filtered JPQL + `findByIdAndOrganizationId` + `recoverStaleProcessingTickets`), `Message`/`MessageRepository`, `MlPrediction`/`MlPredictionRepository`.
  - Implemented `TicketService` & `TicketController` (`POST /api/tickets` -> `201` immediate return, `GET` filtered/paginated, `PUT`, `PATCH /status` with `resolvedAt`/`resolutionNote`, `PATCH /assign` validating same-org membership, `POST /analyze` -> `202`, `GET /predictions`, RBAC `@PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")` on writes).
  - Implemented `TicketAnalysisService` (`@Async` + `@TransactionalEventListener(AFTER_COMMIT)`, `PENDING -> PROCESSING -> COMPLETED/FAILED`, `< 0.60 -> NEEDS_REVIEW`, idempotency guard, startup stale `PROCESSING` recovery).
- **Week 3 & 4 Backend Orchestration — Knowledge Base RAG, Copilot Review, Similar Tickets, AI Quota & Analytics (`backend/`):**
  - Implemented `VectorSqlHelper`, `KnowledgeDocument`/`KnowledgeDocumentRepository`, `DocumentChunkVectorRepository` (`pgvector` cosine similarity `<=>`, strictly org-scoped `d.status = 'READY'`), `KnowledgeService` & `KnowledgeController` (`/api/knowledge/documents`).
  - Implemented `AiGeneration`/`AiGenerationRepository`, `AiFeedback`/`AiFeedbackRepository`, `TicketEmbeddingVectorRepository` (org-scoped `RESOLVED`/`CLOSED` top-3 similar search), `AiQuotaService` (daily UTC per-org quota check -> `429 AI_QUOTA_EXCEEDED`).
  - Implemented `CopilotService` & `CopilotController` (`/generate-response`, `/generations`, `/similar`, `/approve`, `/reject`, `/feedback`) with PII masking before OpenAI calls, citations, and audit logs.
  - Implemented `AnalyticsService` & `AnalyticsController` (`/api/analytics/overview`, `/tickets-by-category`, `/tickets-by-priority`).
- **Week 4 — Deployment Configuration & GitHub Actions CI Verified:**
  - GitHub Actions CI run `#2` (`bad760d`) passed **all 3 jobs** (`Backend (Java 21 + Maven)`, `Frontend (Vitest + Build)`, `AI Service (Pytest)`).
  - Added `frontend/vercel.json` (SPA rewrite), `render.yaml` (Render Blueprint for `resolveai-ai-service` + `resolveai-backend`), and `docs/deployment.md` (Neon `pgvector` + Render + Vercel guide).
  - **Test Scope Note:** `52/52` backend unit & `@WebMvcTest` tests pass (`KnowledgeServiceTest` 2, `CopilotServiceTest` 3, `KnowledgeAndAnalyticsWebTest` 3, plus previous 44) using mocked repositories; also fixed `/error` permitAll in `SecurityConfig` and partial-chunk cleanup (`deleteByDocumentId`) on ingestion failure. Live PostgreSQL + Flyway + `pgvector` SQL execution awaits Docker/Postgres connection.

## Blocked / Pending Prerequisites
- **PostgreSQL + pgvector (Docker Desktop or Neon/Supabase URL):** Needed to run `V1__init.sql` via Flyway and wire `User`, `Organization`, `Membership`, and `Ticket` JPA entities/repositories + `/api/auth/register` & `/api/auth/login`.

## Next Task
1. Connect PostgreSQL + `pgvector` (either install & start **Docker Desktop**, or provide a **Neon/Supabase** Postgres URL in `.env`).
2. Add `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core`, and `flyway-database-postgresql` to `backend/pom.xml`, run `V1__init.sql`, and implement `User` / `Organization` / `Membership` persistence + `/api/auth/register` & `/api/auth/login`.
3. Proceed to Day 5–6 (Ticket CRUD backend + frontend + cross-tenant isolation tests).

## Key Architecture Decisions Locked
- **Embedding Model & Dimension:** OpenAI `text-embedding-3-small` -> `VECTOR(1536)`.
- **Single DB Owner:** Only Spring Boot + Flyway connects to and migrates PostgreSQL. `ai-service` is stateless.
- **ML Artifact Policy:** Lightweight `.joblib` model artifacts in `ai-service/ml/artifacts/` are tracked in Git; raw datasets remain gitignored.
- **File Storage Abstraction:** Uploaded PDFs are stored outside the DB via `FileStorageService` (`storage/` locally, S3-compatible ready).
- **Security:** Stateless JWT (`HS256`), `TenantContext` populated exclusively from verified JWT claims and cleared in `finally`, sliding-window login rate limiter, standardized `401`/`403` JSON `ApiError`.
