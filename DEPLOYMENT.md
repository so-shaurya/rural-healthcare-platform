# Deployment Guide — SIH Healthcare Platform

## Recommended hosting architecture

| Service | Provider | Tier / Est. Cost | Why |
| --- | --- | --- | --- |
| React Frontend (`frontend/sih-operations`) | **Vercel** (or Netlify) | `$0/mo` (Free) | Global HTTPS CDN, automatic Git deploys, SPA routing via `vercel.json`. |
| PostgreSQL 16 | **Neon** | `$0/mo` (Free) | 1 GB storage, 100 CU-hrs/mo, **no 30-day expiry** (unlike Render Free Postgres). Scale-to-zero wakes in ~1–2 s; Spring Hikari timeout is already set to `30000 ms`. |
| Spring Boot API (`backend-spring`) | **Railway** | Hobby `$5/mo` flat (includes `$5` usage credit) | Docker deploy, private internal networking, no 15-min cold sleep, no 512 MB hard limit. |
| Triage ML Wrapper (`ml/Dockerfile.triage`) | **Railway** | Shared inside Hobby credit | Private network (`triage-ml.railway.internal:8000`), only bundles `triage_safety_pipeline_v6.pkl`. Allow ~512 MB–1 GB RAM for `numpy`/`pandas`/`scikit-learn`. |
| Referral ML Wrapper (`ml/Dockerfile.referral`) | **Railway** | Shared inside Hobby credit | Private network (`referral-ml.railway.internal:8002`). Allow ~512 MB–1 GB RAM for CSVs + `load_forecast_model.pkl`. |

**Alternative (Render Free Tier caveat):** Free web services have `512 MB RAM` and sleep after `15 min` idle (~50 s cold start), and **Render Free Postgres expires after 30 days**. If using Render, pair it with Neon Postgres instead of Render Free Postgres and keep an eye on memory usage for the ML containers.

---

## Step-by-step deployment

### 1. Provision PostgreSQL (Neon)
1. Create a new project in [Neon](https://neon.tech) (PostgreSQL 16).
2. Copy the connection credentials (host, database name, user, password).
3. Convert the URI into JDBC format:
   ```text
   DB_URL=jdbc:postgresql://<neon-host>:5432/<db-name>?sslmode=require
   ```
   Flyway migrations (`V1`–`V3`) run automatically when Spring Boot starts.

### 2. Deploy the two Python ML services (Railway)
Create **two** services from the same GitHub repository (`so-shaurya/sih-healthcare-platform`), both with Root Directory = `ml` (no public domain required):

**Service A — `triage-ml`**
- Dockerfile path: `Dockerfile.triage`
- Environment variables:
  ```text
  HOST=0.0.0.0
  PORT=8000
  ```
- Healthcheck path: `/health`

**Service B — `referral-ml`**
- Dockerfile path: `Dockerfile.referral`
- Environment variables:
  ```text
  HOST=0.0.0.0
  PORT=8002
  ```
- Healthcheck path: `/health`

### 3. Deploy the Spring Boot backend (Railway)
Create a service from the repository with Root Directory = `backend-spring`:
- Dockerfile path: `Dockerfile`
- Expose a public HTTPS domain (e.g. `https://sih-backend.up.railway.app`).
- Healthcheck / liveness path: `/actuator/health/liveness` (use `/actuator/health` for aggregate readiness including `mlServices`).
- Required environment variables:
  ```text
  DB_URL=jdbc:postgresql://<neon-host>:5432/<db-name>?sslmode=require
  DB_USERNAME=<neon-user>
  DB_PASSWORD=<neon-password>
  JWT_SECRET=<generate-at-least-32-random-bytes>
  JWT_EXPIRATION_MS=3600000
  CORS_ALLOWED_ORIGINS=https://<your-frontend>.vercel.app
  TRIAGE_ML_URL=http://<triage-private-host>:8000
  REFERRAL_ML_URL=http://<referral-private-host>:8002
  ML_CONNECT_TIMEOUT_MS=2000
  ML_READ_TIMEOUT_MS=25000
  DB_CONNECTION_TIMEOUT_MS=30000
  DB_MAX_POOL_SIZE=5
  ```
  Generate a strong JWT secret locally:
  ```powershell
  [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Minimum 0 -Maximum 256 }))
  ```
- Note: Railway injects `PORT` automatically; `application.yml` reads `${PORT:${APP_PORT:8080}}`.

### 4. Deploy the React frontend (Vercel)
1. Import the GitHub repository in [Vercel](https://vercel.com).
2. Set **Root Directory** to `frontend/sih-operations`.
3. Build command: `npm run build`, Output directory: `dist`.
4. Environment variable:
   ```text
   VITE_API_BASE_URL=https://<your-railway-backend-domain>
   ```
5. Deploy, then confirm the resulting `https://*.vercel.app` URL matches `CORS_ALLOWED_ORIGINS` on the backend (redeploy backend if changed).

### 5. Post-deploy smoke test (public URLs)
1. `GET https://<backend>/actuator/health` → confirm `"status":"UP"` and `"mlServices":{"status":"UP","details":{"triage":"UP","referral":"UP"}}`.
2. Open `https://<frontend>` → register an `ASHA` user and a `DOCTOR` user (public `ADMIN` registration must return an error).
3. As `ASHA`: create a patient → create a `NORMAL` encounter → run real triage (`RED`/`YELLOW`/`GREEN`) → record condition (`validated_manual_output`).
4. As `DOCTOR`: review the encounter (`referralRequired: true`) → generate facility ranking → confirm a facility → record treatment → add follow-up (`OPEN`) → add closing follow-up (`CLOSED`).
5. Confirm `Dashboard` counts reflect the persisted database records and Swagger UI loads at `https://<backend>/swagger-ui/index.html`.
6. (Optional) Promote an initial admin directly in PostgreSQL (`UPDATE users SET role = 'ADMIN' WHERE username = '<email>';`) and verify `User admin` page works and blocks self-demotion/disabling.

---

## Local full-stack startup (Docker Compose)

When Docker is available:
```bash
cp .env.example .env   # fill in POSTGRES_PASSWORD and a 32+ byte JWT_SECRET
docker compose up --build
```
- Frontend: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- PostgreSQL: `localhost:5432`
