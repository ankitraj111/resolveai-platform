# PROJECT_STATE.md — ResolveAI Live Progress

**Last Updated:** 2026-12-03
**Current Phase:** Week 1 — Day 2 Complete (All 3 Services Verified) -> Day 3 Schema Written (Awaiting Postgres/Docker)

## Completed
- **Day 1 — Monorepo, Docs & Docker Setup:**
  - Monorepo structure created (`frontend/`, `backend/`, `ai-service/`, `infrastructure/`, `docs/`, `storage/`, `.github/workflows/`).
  - Governance & architecture docs created (`AGENTS.md`, `PROJECT_STATE.md`, `docs/MASTER_PROMPT.md`, `docs/architecture.md`, `docs/database-schema.md`, `docs/api-documentation.md`).
  - Dockerfiles (`frontend/`, `backend/`, `ai-service/`), `infrastructure/docker-compose.yml`, and `infrastructure/database/init-pgvector.sql` created.
  - Local `.env` created from `.env.example` and verified ignored by `.gitignore`.
- **Day 2 — All 3 Service Skeletons Built & Verified:**
  - **`frontend/`:** React 18 + TypeScript + Vite + Tailwind CSS + React Router + Axios client + `StatusBadge` + Vitest + React Testing Library (`npm test` 2/2 passed; `npm run build` succeeded).
  - **`ai-service/`:** FastAPI + Pydantic Settings + `/health` endpoint + Pytest (`pytest -v` 1/1 passed inside `.venv`).
  - **`backend/`:** Java 21.0.12.1 + Maven Wrapper (`./mvnw`) + Spring Boot 3.3.6 skeleton (`pom.xml`, `ResolveAiApplication`, `ApiError`, `GlobalExceptionHandler`, `Enums`, `CorsConfig`, `FileStorageService`, `application.yml`, `ResolveAiApplicationTests`) — `./mvnw -B test` 1/1 passed (`BUILD SUCCESS`).
  - **`.github/workflows/ci.yml`:** CI pipeline configured for `frontend`, `ai-service`, and `backend` (`./mvnw -B test`).
- **Day 3 — Initial Database Schema Migration Written:**
  - `backend/src/main/resources/db/migration/V1__init.sql` created (13 tables, UUID PKs, foreign keys & delete policies, indexes, `pgcrypto`, `vector`, and `VECTOR(1536)` + HNSW indexes).

## Blocked / Pending Prerequisites
- **PostgreSQL + pgvector / Docker Desktop:** `docker` and `psql` are not installed on the Mac yet, so `V1__init.sql` has not yet been executed against a live PostgreSQL + `pgvector` instance, and JPA/Flyway dependencies have not yet been wired into `backend/pom.xml`.
- **Git identity:** `git config user.name` and `git config user.email` are not set yet on this Mac.

## Next Task (Day 3 Execution + Day 4 Prep)
1. Install and start **Docker Desktop** (Apple Silicon) so `resolveai-postgres` (`pgvector/pgvector:pg16`) can run.
2. Add `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core`, and `flyway-database-postgresql` to `backend/pom.xml` and run Flyway `V1__init.sql` against `resolveai-postgres`.
3. Verify all 13 tables and `pgvector` HNSW indexes in Postgres, then proceed to Day 4 (Organization, User, Membership & JWT Auth).

## Key Architecture Decisions Locked
- **Embedding Model & Dimension:** OpenAI `text-embedding-3-small` -> `VECTOR(1536)`.
- **Single DB Owner:** Only Spring Boot + Flyway connects to and migrates PostgreSQL. `ai-service` is stateless.
- **ML Artifact Policy:** Lightweight `.joblib` model artifacts in `ai-service/ml/artifacts/` are tracked in Git; raw datasets remain gitignored.
- **File Storage Abstraction:** Uploaded PDFs are stored outside the DB via `FileStorageService` (`storage/` locally, S3-compatible ready).
- **Demo & Seed Assets:** SQL seed scripts in `backend/src/main/resources/db/seed/`, sample knowledge PDF in `docs/demo/`, and README screenshots in `docs/screenshots/`.
- **ML Footprint (Free-Tier Safe):** TF-IDF + Logistic Regression (`scikit-learn`) for classification; lightweight sentiment; transparent rule-based priority baseline.
