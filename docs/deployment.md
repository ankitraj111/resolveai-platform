# ResolveAI — Free-Tier Deployment Guide

Recommended production topology optimized for free-tier limits:
- **PostgreSQL + `pgvector`:** Neon (or Supabase)
- **Spring Boot Backend + FastAPI AI Service:** Render (`render.yaml` Blueprint)
- **React Frontend:** Vercel (`frontend/vercel.json`)

---

## 1. Provision PostgreSQL + `pgvector` (Neon)
1. Create a free PostgreSQL project on Neon.
2. Open the Neon SQL Editor and enable extensions:
   ```sql
   CREATE EXTENSION IF NOT EXISTS pgcrypto;
   CREATE EXTENSION IF NOT EXISTS vector;
   ```
3. Note your JDBC connection string:
   `jdbc:postgresql://<host>/<dbname>?sslmode=require`
4. Optional (for seeded recruiter demo): run `backend/src/main/resources/db/seed/demo_seed.sql` **after** Flyway creates the schema on first backend boot.

---

## 2. Deploy Backend & AI Service (Render)
1. Connect your GitHub repo (`ankitraj111/resolveai-platform`) in Render using **New -> Blueprint** (auto-reads `render.yaml`).
2. Fill the required secret environment variables on `resolveai-backend`:
   - `SPRING_DATASOURCE_URL` (JDBC URL above)
   - `SPRING_DATASOURCE_USERNAME`
   - `SPRING_DATASOURCE_PASSWORD`
   - `JWT_SECRET` (random >= 32-byte string)
   - `OPENAI_API_KEY`
   - `APP_CORS_ALLOWED_ORIGINS` (your Vercel URL, e.g. `https://resolveai-ui.vercel.app`)
3. Verify health endpoints:
   - `GET https://<ai-service>.onrender.com/health` -> `"model_loaded": true`
   - `GET https://<backend>.onrender.com/actuator/health` -> `"status": "UP"`

> **Free-Tier Note:** Render free instances sleep after 15 minutes of inactivity; the first request after idle may take 30–60 seconds (cold start).

---

## 3. Deploy Frontend (Vercel)
1. Import `ankitraj111/resolveai-platform` in Vercel with **Root Directory** set to `frontend`.
2. Add environment variable:
   - `VITE_API_BASE_URL=https://<backend>.onrender.com/api`
3. `frontend/vercel.json` handles SPA client-side routing (`/* -> /index.html`).
4. Update `APP_CORS_ALLOWED_ORIGINS` on Render to include the final Vercel production URL.
