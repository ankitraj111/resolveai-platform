# ResolveAI — AI-Powered Customer Intelligence & Automation Platform

Multi-tenant SaaS platform that helps customer support teams triage tickets, classify issues with ML, analyze sentiment, enforce PII masking before external LLM calls, retrieve grounded company knowledge via RAG (`pgvector`), and draft responses with mandatory human agent approval.

> **Current Implementation Status:**
> - **Implemented, Tested & Deployed Live:** Monorepo & Docker Compose topology, React + TypeScript SaaS UI (`10/10` Vitest tests, deployed on Vercel), FastAPI ML Inference service (`5/5` Pytest tests, `285 KB` TF-IDF + Logistic Regression model, deployed on Render), Spring Boot 3 Backend (`56/56` JUnit/MockMvc tests, JWT + TenantContext + Rate Limiter + PII Masking + PDFBox + Flyway `V1__init.sql` + JPA Specifications + OpenAI/Gemini RAG & Copilot orchestration, deployed on Render), and Neon PostgreSQL + `pgvector` (`0.8.7`).
> - **Live URLs:**
>   - **Frontend (Vercel):** `https://resolveai-platform.vercel.app`
>   - **Backend API (Render):** `https://resolveai-backend-gmqb.onrender.com`
>   - **AI/ML Inference Service (Render):** `https://resolveai-ai-service.onrender.com`
> - **LLM Support (OpenAI or Google Gemini):** Auth, Ticket CRUD, Dashboard Analytics, and ML Triage (category/sentiment/priority) run live without an external LLM key. Setting `GEMINI_API_KEY` (`gemini-3.5-flash-lite` + `gemini-embedding-001` at `1536` dims) or `OPENAI_API_KEY` on Render (`resolveai-backend`) unlocks PDF chunk embeddings, similar resolved ticket vector search, and AI Copilot response drafting (returns `503 AI_NOT_CONFIGURED` cleanly until set).

---

## Architecture

```text
React + TypeScript (frontend/)
        │  HTTPS / REST (JWT)
        ▼
Spring Boot 3 / Java 21 (backend/) ──► PostgreSQL 16 + pgvector (Single DB Owner)
        │
        ├──► Python FastAPI (ai-service/) — Stateless ML Inference Only
        │      (TF-IDF + LogReg category, lightweight sentiment, rule-based priority)
        │
        └──► OpenAI API — PII-Masked Embeddings (1536 dims) & Grounded RAG Drafts
```

See [docs/architecture.md](docs/architecture.md), [docs/database-schema.md](docs/database-schema.md), and [docs/api-documentation.md](docs/api-documentation.md) for full contracts.

---

## Technology Stack

- **Frontend:** React 18, TypeScript, Vite, Tailwind CSS, React Router, Axios, Vitest + React Testing Library
- **Backend:** Java 21, Spring Boot 3.3.6, Spring Security (Stateless JWT + BCrypt), Apache PDFBox 3.0.3, Maven Wrapper (`./mvnw`), Flyway (SQL ready)
- **AI / ML Service:** Python, FastAPI, scikit-learn, NumPy, Joblib, Pytest
- **Generative AI & RAG:** OpenAI `text-embedding-3-small` (`1536` dims) + `gpt-4o-mini`, regex PII masking (`[EMAIL]`, `[PHONE]`, `[CARD]`), prompt-injection delimiters, citation tracking
- **Database & Infra:** PostgreSQL 16 + `pgvector`, Docker, Docker Compose, GitHub Actions CI

---

## ML Classification Evaluation (Actual Observed Results)

- **Dataset:** `bitext/Bitext-customer-support-llm-chatbot-training-dataset` (`cdla-sharing-1.0`)
- **Deduplication & Splits:** `26,872` raw rows -> `24,274` deduplicated instructions -> stratified `70/15/15` split (`16,991` train / `3,641` validation / `3,642` test, `random_state=42`)
- **Model:** `TF-IDF (1-2 grams, max_features=15000)` + `LogisticRegression(class_weight="balanced")` saved as `ai-service/ml/artifacts/ticket_classifier_v1.joblib` (`285 KB`)
- **Held-Out Test Metrics (`3,642` rows):**
  - Accuracy: `0.9975`
  - Macro Precision: `0.9971`
  - Macro Recall: `0.9977`
  - Macro F1: `0.9974`
  - Weighted F1: `0.9975`

### Honest ML Limitations
1. **Synthetic Dataset Bias:** Bitext is template/LLM-generated; real-world customer tickets are noisier and will yield lower accuracy than the held-out Bitext test split.
2. **Narrow `Technical Support` Coverage:** Bitext is retail-focused (`registration_problems` serves as the proxy for `Technical Support`); general app crash/500-error tickets require domain-specific training samples.
3. **Uncalibrated Confidence:** `LogisticRegression.predict_proba` scores on TF-IDF features are used as a heuristic triage threshold (`< 0.60 -> NEEDS_REVIEW`), not calibrated probabilities.
4. **Sentiment & Priority:** Sentiment uses a lightweight English lexicon/negation baseline (weaker on Hinglish/code-mixed text). Priority is explicitly `RULE_BASED`, not a trained ML model.

See [docs/ml-label-mapping.md](docs/ml-label-mapping.md) and [ai-service/ml/evaluation/metrics_v1.json](ai-service/ml/evaluation/metrics_v1.json).

---

## Environment Setup & Testing

1. Copy environment template (never commit `.env`):
   ```bash
   cp .env.example .env
   ```
2. Run automated test suites:
   - **Backend (Java 21):**
     ```bash
     cd backend && ./mvnw -B test
     ```
   - **Frontend (Node 20):**
     ```bash
     cd frontend && npm ci && npm test && npm run build
     ```
   - **AI Service (Python):**
     ```bash
     cd ai-service && .venv/bin/pytest -v
     ```
3. Run via Docker Compose (requires Docker Desktop):
   ```bash
   docker compose -f infrastructure/docker-compose.yml --env-file .env up --build
   ```
4. Cloud Deployment (Vercel + Render + Neon `pgvector`): see [docs/deployment.md](docs/deployment.md) and [render.yaml](render.yaml).

---

## Demo Data & Sample Policy PDF
- Sample knowledge base PDF: [docs/demo/resolveai-support-policy.pdf](docs/demo/resolveai-support-policy.pdf)
- Demo seed SQL (demo-only credentials `demo.admin@resolveai.dev` / `Demo@1234`, quota capped at `20`/day): [backend/src/main/resources/db/seed/demo_seed.sql](backend/src/main/resources/db/seed/demo_seed.sql)

---

## Future Enhancements (Out of MVP Scope)
- LLM cost and latency analytics dashboard
- Advanced Hinglish / code-mixed sentiment model
- SLA timers and automated escalation engine
- Gmail API email-to-ticket integration
- Redis queue and distributed caching
- Advanced automation rule engine
- PostgreSQL Row-Level Security (RLS)
