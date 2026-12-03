# ResolveAI Platform

Multi-tenant, AI-powered customer support intelligence & human-in-the-loop automation platform.

> **Status:** Day 1 — Repository structure, architectural contracts, documentation, and Docker setup initialized. Application code will be built incrementally starting Week 1 / Day 2.

## Architecture Overview

- **`frontend/`** — React, TypeScript, Vite, Tailwind CSS (UI & Human Approval Workflow)
- **`backend/`** — Java 21, Spring Boot 3, Spring Security (JWT), Flyway, JPA (Auth, Multi-Tenant Isolation, Ticket CRUD, PDF/RAG Orchestration, PII Masking, OpenAI Integration, Audit Logs)
- **`ai-service/`** — Python, FastAPI, scikit-learn (Stateless ML Inference: Classification, Sentiment, Rule-Based Priority Baseline)
- **`infrastructure/`** — Docker Compose (`pgvector/pgvector:pg16`, `ai-service`, `backend`, `frontend`)
- **`docs/`** — Master prompt, architecture, database schema, and API contract

## Local Prerequisites

- **Docker Desktop** (required to run PostgreSQL + `pgvector` and the full containerized stack)
- Optional for local IDE runs outside Docker: Java 21, Maven, Node.js 20+, Python 3.9+

## Environment Setup

1. Copy `.env.example` to `.env` and fill in your local values (never commit `.env`):
   ```bash
   cp .env.example .env
   ```
2. Once Day 2+ application code is added, run the full stack via Docker Compose:
   ```bash
   docker compose -f infrastructure/docker-compose.yml --env-file .env up --build
   ```

## Documentation

- [Master Project Prompt](docs/MASTER_PROMPT.md)
- [Architecture](docs/architecture.md)
- [Database Schema](docs/database-schema.md)
- [API Documentation & Enums](docs/api-documentation.md)

## Future Enhancements (Out of MVP Scope)
- LLM cost and latency analytics dashboard
- Advanced Hinglish / code-mixed sentiment model
- SLA timers and automated escalation engine
- Gmail API email-to-ticket integration
- Redis queue and distributed caching
- Advanced automation rule engine
- PostgreSQL Row-Level Security (RLS)
