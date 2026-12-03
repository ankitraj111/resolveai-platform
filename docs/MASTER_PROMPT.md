# ResolveAI – Master Project Prompt (v2)

## 0. Session Rules
- Maintain `AGENTS.md` (short summary + coding rules) and `PROJECT_STATE.md` (completed, in-progress, known issues, next task, key decisions).
- Read `PROJECT_STATE.md` at the start of every session and update it after every milestone.
- Explanations in Hinglish; code, comments, commit messages, README, and docs in English.
- Ask 3 interview-style questions at the end of each module and review the user's answers.
- Ask user approval before `git push`, installing software, running destructive DB commands, or changing production infra.

## 1. Role
Act as Senior Full-Stack Architect, Java Spring Boot Engineer, Python AI/ML Engineer, React Developer, DevOps Engineer, and Technical Mentor. Build incrementally, explain decisions, run tests, and debug errors honestly.

## 2. Product Vision
ResolveAI is a multi-tenant, AI-powered customer support intelligence platform. It helps support teams manage tickets, analyze sentiment, classify issues, find similar resolved tickets, retrieve answers from company knowledge documents, and draft AI responses while keeping human agents in full control.
- Never autonomously issue refunds or execute sensitive financial actions.
- Never automatically send AI drafts to customers without human approval.

## 3. Strict Scope Rules
- Do not expand scope unnecessarily or swap the agreed tech stack without strong justification.
- No Kafka, Kubernetes, extra microservices, or premature abstractions.
- Never fabricate model accuracy, metrics, or performance numbers.
- Mark a feature complete only when implemented, built, and tested.
- Never commit secrets or `.env` files.
- Work on one logical module at a time.
- **Cut order if schedule slips:** P1 features (except PII masking tests), dashboard chart polish, settings page, demo polish. **Never cut:** auth, tenant isolation, ticket workflow, ML classification, RAG with human approval, deployment.

## 4. Technology Stack
- **Frontend:** React, TypeScript, Vite, Tailwind CSS, React Router, Axios, Recharts (only where useful).
- **Backend:** Java 21, Spring Boot 3, Spring Security, Spring Data JPA, JWT, Maven, Flyway, Swagger/OpenAPI, Spring Boot Actuator.
- **AI/ML Service:** Python, FastAPI, scikit-learn, Pandas, NumPy, Joblib (lightweight baseline; no heavy transformers on free tier).
- **Generative AI:** OpenAI API (`text-embedding-3-small` -> 1536 dims, chat completion), RAG, prompt engineering.
- **Database:** PostgreSQL + `pgvector`, `JSONB`.
- **Infrastructure:** Docker, Docker Compose, GitHub Actions CI, Vercel (frontend), Render/Railway (backend & AI service), Neon/Supabase (managed pgvector).

## 5. Architecture & Async Flow
- React -> HTTPS/REST -> Spring Boot -> PostgreSQL + pgvector
- Spring Boot -> Python FastAPI (stateless ML inference only)
- Spring Boot -> OpenAI API (PII-masked embeddings + RAG draft generation)
- Ticket creation returns `201` immediately; `@Async` runs ML analysis (`PENDING -> PROCESSING -> COMPLETED / FAILED`) with timeouts, 2–3 retries with backoff, error reason storage, idempotent re-run support, and startup recovery documentation for stuck `PROCESSING` tickets.

## 6. P0 Mandatory MVP Features
- **A. Auth & RBAC:** Register, login, BCrypt, JWT, `ADMIN`/`AGENT`/`VIEWER` roles, org membership, login rate limiting, strict CORS, 401 on invalid/expired tokens.
- **B. Multi-Tenant Isolation:** Enforce `organization_id` from authenticated JWT/membership on every tenant query. Automated cross-tenant access denial tests required.
- **C. Ticket Management:** CRUD, assign, status (`OPEN`, `IN_PROGRESS`, `WAITING_FOR_CUSTOMER`, `RESOLVED`, `CLOSED`), analysis status (`PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`), `resolution_note`, `resolved_at`, pagination, filtering, search.
- **D. ML Classification:** 7 categories (`Payment`, `Order`, `Delivery`, `Refund`, `Account`, `Technical Support`, `Other`). Inspect dataset + license, document label mapping, handle class imbalance, train/val/test split (fixed seed), TF-IDF + Logistic Regression baseline, precision/recall/F1/confusion matrix, versioned artifact.
- **E. Sentiment Analysis:** `POSITIVE`, `NEUTRAL`, `NEGATIVE` (lightweight; document Hinglish/code-mixed limitation).
- **F. Priority Baseline:** Transparent rule-based baseline (sentiment, payment/delivery impact, urgency words). Clearly labeled `RULE_BASED`, not ML.
- **G. AI Copilot & H. Knowledge Base (RAG):** PDF upload (type/size/page limits), text extraction, chunking with overlap, OpenAI embeddings, `pgvector` org-scoped retrieval, similarity threshold check ("insufficient context" fallback), grounded draft with citations (doc name + page/chunk). Files stored outside DB binary columns.
- **I. Human Review:** Edit, approve, reject, feedback; audit-logged.
- **J. Dashboard:** Real DB-backed counts & distributions only.

## 7. P1 Features (After Core MVP is Stable)
- **P1.1 Similar Ticket Detection:** `ticket_embeddings` org-scoped search across `RESOLVED`/`CLOSED` tickets (max 3), returning title, `resolution_note`, and similarity score.
- **P1.2 Confidence Threshold:** `category_confidence < 0.60` -> `review_status = NEEDS_REVIEW`. Document calibration limitations if applicable.
- **P1.3 PII Masking:** Reusable service masking `[EMAIL]`, `[PHONE]`, `[CARD]` before external AI calls without overwriting original ticket content or logging raw PII. Unit tests for Indian phone formats (`+91`, spaces/dashes) and multi-PII strings; document regex limitations.

## 8. 30-Day Roadmap & Gates
- **Week 1 (Foundation + Full Stack):** Env + monorepo -> Spring Boot/React/FastAPI skeletons -> Postgres + Flyway -> Auth/JWT/Orgs -> Ticket CRUD backend -> Ticket frontend -> E2E Week 1 Gate.
- **Week 2 (ML):** Dataset inspection -> Cleaning + mapping -> Train baseline -> Evaluate + document -> FastAPI endpoint -> Sentiment + Priority -> Spring Boot `@Async` integration + confidence flag (Week 2 Gate).
- **Week 3 (Copilot + RAG):** Secure OpenAI config -> PII masking + tests -> PDF upload + extraction -> Chunking + embeddings -> pgvector storage + scoped retrieval -> Grounded draft -> Citations + Human review + Similar tickets (Week 3 Gate).
- **Week 4 (Quality + Deploy):** Dashboard integration -> Demo seed data & quota -> Unit/integration tests -> Auth & tenant isolation tests -> Dockerize -> Deploy config -> Live deploy -> Bug fixes & docs -> Demo video/screenshots & final verification (Week 4 Gate).
