# ResolveAI — Shared API Contract & Enums (Single Source of Truth)

All three layers (`frontend/`, `backend/`, `ai-service/`) MUST adhere to the exact enum values and error structure defined here.

## 1. Shared Enums

- **Role:** `ADMIN`, `AGENT`, `VIEWER`
- **TicketStatus:** `OPEN`, `IN_PROGRESS`, `WAITING_FOR_CUSTOMER`, `RESOLVED`, `CLOSED`
- **AnalysisStatus:** `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`
- **ReviewStatus:** `NOT_REQUIRED`, `NEEDS_REVIEW`, `REVIEWED`
- **TicketCategory:** `Payment`, `Order`, `Delivery`, `Refund`, `Account`, `Technical Support`, `Other`
- **Sentiment:** `POSITIVE`, `NEUTRAL`, `NEGATIVE`
- **Priority:** `LOW`, `MEDIUM`, `HIGH`, `URGENT`
- **PredictionSource:** `ML`, `RULE_BASED`
- **DocumentStatus:** `UPLOADED`, `PROCESSING`, `READY`, `FAILED`
- **GenerationStatus:** `DRAFT`, `APPROVED`, `REJECTED`

## 2. Standard Error Response DTO

```json
{
  "code": "RESOURCE_NOT_FOUND",
  "message": "Ticket not found",
  "timestamp": "2026-12-03T16:55:00Z",
  "path": "/api/tickets/123"
}
```

## 3. Spring Boot REST Endpoints (`/api/**`)

### Auth & Organizations
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
- `GET /api/organizations/current`
- `GET /api/organizations/members`

### Tickets
- `POST /api/tickets` -> returns `201 Created` immediately; triggers `@Async` analysis
- `GET /api/tickets` -> paginated (`page`, `size`, `status`, `priority`, `category`, `search`)
- `GET /api/tickets/{id}`
- `PUT /api/tickets/{id}`
- `PATCH /api/tickets/{id}/status` (accepts `status` and optional `resolutionNote`)
- `PATCH /api/tickets/{id}/assign`
- `GET /api/tickets/{id}/similar` (max 3 org-scoped `RESOLVED`/`CLOSED` tickets)

### AI Copilot & Predictions
- `POST /api/tickets/{id}/analyze` (manual idempotent re-run)
- `GET /api/tickets/{id}/predictions`
- `POST /api/tickets/{id}/generate-response`
- `GET /api/tickets/{id}/generations`
- `POST /api/ai-generations/{id}/approve`
- `POST /api/ai-generations/{id}/reject`
- `POST /api/ai-generations/{id}/feedback`

### Knowledge Base & Analytics & Health
- `POST /api/knowledge/documents` (multipart PDF upload)
- `GET /api/knowledge/documents`
- `GET /api/knowledge/documents/{id}`
- `DELETE /api/knowledge/documents/{id}`
- `GET /api/analytics/overview`
- `GET /api/analytics/tickets-by-category`
- `GET /api/analytics/tickets-by-priority`
- `GET /actuator/health`

## 4. Python FastAPI Internal Endpoints (`ai-service/`)
- `GET /health` -> `{"status": "ok", "model_loaded": true, "model_version": "..."}`
- `POST /api/v1/predict` -> accepts `{ "title": "...", "description": "..." }`, returns category, `category_confidence`, `sentiment`, `predicted_priority`, `model_name`, `model_version`, `priority_source`.
