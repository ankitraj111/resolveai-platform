# AGENTS.md — ResolveAI Project Rules

This file summarizes the mandatory rules for any AI coding agent working on `resolveai-platform`.
Read `PROJECT_STATE.md` at the start of every session and update it after every completed milestone.

## 1. Communication & Language
- Explain concepts, decisions, and progress to the user in **Hinglish** (simple Hindi + English technical terms).
- Write all **code, comments, docstrings, commit messages, README, and docs in English**.
- Work as a Senior Engineer & Technical Mentor. At the end of each module, ask **3 interview-style questions** related to that module and review the user's answers.

## 2. Strict Scope, Pre-Work Audit & Honesty Rules
- **Mandatory Pre-Work Audit:** Before starting ANY new module, audit all previously built code, SQL migrations, Docker configs, and tests for bugs, duplication, memory leaks, security gaps, and performance optimizations. Fix issues before adding new code.
- Build **one logical module at a time** (Backend/DB → Frontend → AI Service → RAG → P1 → Deploy).
- Do NOT expand scope (no Kafka, Kubernetes, extra microservices, PostgreSQL RLS, or Redis unless strictly required).
- Do NOT fabricate accuracy, metrics, performance numbers, or claim tests passed without running them.
- Never overwrite or delete existing files without inspecting them first.
- Ask for user approval before `git push`, installing software, running destructive DB commands, or modifying production infrastructure.

## 3. Zero-Duplication Ownership
- **`frontend/` (React + TS + Vite + Tailwind):** UI, client validation, auth token handling, AI draft edit/approve/reject UI, charts. No business rules, no OpenAI keys.
- **`backend/` (Java 21 + Spring Boot 3):** Single source of truth for DB/Flyway migrations, `user/` (User entity & repository), `auth/` (JWT login/register), RBAC, multi-tenant `organization_id` isolation, Ticket CRUD, PDF upload/chunking via `FileStorageService` (`storage/` locally, S3-ready), PII masking, OpenAI Embeddings/RAG/Generation, Audit logs, `@Async` orchestration.
- **`ai-service/` (Python + FastAPI + scikit-learn):** Stateless ML inference ONLY (ticket category + confidence, lightweight sentiment, transparent rule-based priority baseline). No DB access, no auth, no OpenAI calls. Trained `.joblib` artifacts live in `ai-service/ml/artifacts/` and are tracked in Git; raw datasets are gitignored.
- **`infrastructure/` (Docker + Postgres/pgvector):** Containerized DB, backend, AI service, and frontend.

## 4. Security & AI Safety
- Never commit `.env` or secrets. All secrets via environment variables.
- Enforce `organization_id` from authenticated JWT/membership on every tenant-owned query — never trust tenant IDs from request bodies/URLs.
- Always mask PII (`[EMAIL]`, `[PHONE]`, `[CARD]`) before sending customer text to OpenAI. Never overwrite original ticket content.
- Treat customer messages and uploaded PDFs as untrusted data (prompt injection delimiters).
- Never auto-send responses to customers or execute financial actions (refunds, etc.). Human approval is mandatory.

## 5. Definition of Done (Per Module)
1. Application builds and relevant tests pass (actual output verified).
2. API behavior and DB migrations verified.
3. No security or tenant-isolation regressions.
4. `PROJECT_STATE.md` and `docs/` updated.
5. 3 interview questions asked and reviewed.
