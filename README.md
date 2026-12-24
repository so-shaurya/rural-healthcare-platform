# SIH Healthcare Platform

A backend-focused rural healthcare operations platform built with **Spring Boot 3 (Java 21)**, **PostgreSQL + Flyway**, **React + TypeScript (Vite)**, and transport-only **Python ML wrappers** around frozen triage and referral models.

It supports **ASHA workers**, **doctors**, and **administrators** across patient registration, clinical encounters, triage, condition entry, doctor review, referral ranking and confirmation, special-case prioritisation, treatment, follow-up, and case closure.

## Architecture

```text
React + TypeScript UI (frontend/sih-operations)
        │  HTTPS / JSON + Bearer JWT
        ▼
Spring Boot API (backend-spring)  ──────────────► PostgreSQL (Flyway migrations)
        │
        ├──► Triage Wrapper (ml/SIH healthcare/triage_api.py :8000)
        │       └── frozen triage_safety_pipeline_v6.pkl
        │
        └──► Referral Wrapper (ml/referral_service.py :8002)
                └── frozen referral_engine.py + CSVs + load_forecast_model.pkl
```

### Key architectural guarantees

- **Primary backend:** `backend-spring` (Spring Boot 3.4.5, Java 21, Maven).
- **Frozen ML boundary:** Java never imports or modifies models, thresholds, preprocessing, or datasets under `ml/`. Both wrappers expose `GET /health` and call frozen engines unchanged.
- **Triage/symptom separation:** Triage receives only vitals, RFV codes, and chronic history; symptoms and suspected condition (`validated_manual_output`) remain separate until the server-side referral merger.
- **Special-case bypass:** P1/P2/P3 maternal and sensitive-care encounters bypass normal referral ranking and route via a persistent priority queue.
- **No fake data:** Dashboard counts and clinical records come strictly from persisted database rows.
- **Security:** Stateless JWT auth, BCrypt password hashing, strict RBAC (`ASHA`, `DOCTOR`, `ADMIN`). Public registration accepts only `ASHA` and `DOCTOR` — never `ADMIN`.

## Technology stack

| Layer | Technologies |
| --- | --- |
| Backend | Java 21, Spring Boot 3.4.5, Spring Security, JWT (`jjwt` 0.12.6), Spring Data JPA, Hibernate validation, Flyway, Actuator, OpenAPI/Swagger, H2 (tests) |
| Database | PostgreSQL 16 (production/Compose), Flyway migrations (`V1`–`V3`) |
| Frontend | React, TypeScript, Vite (`frontend/sih-operations`) |
| ML Wrappers | Python 3.12, scikit-learn 1.7.2, numpy 2.3.3, pandas 2.3.3, joblib 1.5.2 |
| Infra / CI | Docker, Docker Compose, Nginx, GitHub Actions (`.github/workflows/ci.yml`) |

## Core workflows

- **NORMAL workflow:** Register patient → Create `NORMAL` encounter → Triage (`RED`/`YELLOW`/`GREEN`) → Symptoms & condition entry → Doctor review → Server-merged referral ranking → Facility confirmation → Treatment → Follow-up(s) → Closure.
- **SPECIAL workflow:** Register patient → Create `SPECIAL` encounter → Classify P1/P2/P3 (with pregnancy validation for female patients) → Priority queue (priority ASC, arrival ASC) → Treatment → Follow-up(s) → Closure.

## API overview

Interactive OpenAPI documentation is served at `/swagger-ui/index.html` and `/v3/api-docs`.

| Group | Endpoints |
| --- | --- |
| Auth | `POST /api/auth/register` (ASHA/DOCTOR only), `POST /api/auth/login`, `GET /api/auth/me` |
| Patients & Encounters | `GET/POST /api/v1/patients`, `GET /api/v1/patients/{externalId}`, `POST /api/v1/patients/{externalId}/encounters`, `GET /api/v1/encounters`, `GET /api/v1/encounters/{id}`, `GET /api/v1/encounters/{id}/detail` |
| Worklists | `GET /api/v1/worklists/triage`, `/condition`, `/doctor-review`, `/referral` |
| Clinical History | `GET /api/v1/encounters/{id}/triage-result`, `/doctor-review`, `/referral`, `/treatments`, `/followups`, `GET /api/condition/{id}` |
| Clinical Actions | `POST /api/triage/{id}`, `/api/condition/{id}`, `/api/doctor-review/{id}`, `/api/referral/{id}`, `/api/referral/{id}/confirm`, `/api/special/{id}`, `GET /api/special-queue`, `POST /api/treatment/{id}`, `/api/followup/{id}` |
| Dashboard & Admin | `GET /api/v1/dashboard`, `GET /api/admin/users`, `GET /api/admin/users/{id}`, `PATCH /api/admin/users/{id}` |
| Health | `GET /actuator/health`, `GET /actuator/health/liveness` |

See [`backend-spring/README.md`](backend-spring/README.md) for complete role-matrix details.

## Quick start with Docker Compose

1. Copy `.env.example` to `.env` and fill in strong values for `POSTGRES_PASSWORD` and `JWT_SECRET` (at least 32 random bytes).
2. Start the full stack:

```bash
docker compose up --build
```

Services:
- Frontend UI: `http://localhost:3000`
- Spring Boot API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- PostgreSQL: `localhost:5432`
- Triage wrapper (local loopback): `http://127.0.0.1:8000/health`
- Referral wrapper (local loopback): `http://127.0.0.1:8002/health`

## Manual local development

### 1. Python ML wrappers

```powershell
python -m pip install -r "ml\SIH healthcare\requirements.txt" -r "ml\referral engine\requirements.txt"
python "ml\SIH healthcare\triage_api.py"   # :8000
python "ml\referral_service.py"             # :8002
```

Both wrappers honor `HOST` and `PORT` environment variables (defaulting to `127.0.0.1`).

### 2. Spring Boot backend

Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` (32+ bytes), then:

```powershell
cd backend-spring
mvn spring-boot:run
```

Run automated tests (uses H2 in PostgreSQL compatibility mode with Flyway migrations):

```powershell
cd backend-spring
mvn verify
```

### 3. React frontend

```powershell
cd frontend\sih-operations
npm install
npm run dev      # http://localhost:5173
npm run build    # production build
```

Configure `VITE_API_BASE_URL` (defaults to `http://localhost:8080`).

## Environment variables

See [`.env.example`](.env.example) for all configuration keys (`POSTGRES_*`, `DB_*`, `APP_PORT`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGINS`, `TRIAGE_ML_URL`, `REFERRAL_ML_URL`, `ML_CONNECT_TIMEOUT_MS`, `ML_READ_TIMEOUT_MS`, `VITE_API_BASE_URL`). Never commit real credentials or `.env` files.

## Frozen ML integrity

[`ML_ASSET_HASHES.txt`](ML_ASSET_HASHES.txt) stores the SHA-256 baseline for all frozen Python engines, serialized models, and referral CSVs. GitHub Actions CI verifies these hashes on every push and pull request.

## Deployment notes

- Build and deploy the four stateless services (`triage-ml`, `referral-ml`, `backend`, `frontend`) plus a managed PostgreSQL 16 database.
- Set `TRIAGE_ML_URL` and `REFERRAL_ML_URL` on the backend to the private/internal URLs of the ML services.
- Set `CORS_ALLOWED_ORIGINS` on the backend to the deployed frontend HTTPS origin, and pass the backend HTTPS URL as `VITE_API_BASE_URL` when building the frontend image.
- Note: Use `/actuator/health/liveness` for orchestrator liveness probes so cold-starting ML wrappers do not restart the backend container; `/actuator/health` reports aggregate dependency readiness including `mlServices`.

## Verification status

- **Backend (`mvn verify`):** Verified locally with H2 + Flyway (live ML adapter integration test is opt-in via `-DliveMl=true`).
- **Frontend (`npm run build`):** Type-checked and bundled cleanly with Vite.
- **Frozen ML asset hashes:** Verified against `ML_ASSET_HASHES.txt`.
- **PostgreSQL live container/server verification:** Not yet executed locally (PostgreSQL and Docker CLI are not installed in the current development machine); migrations and JDBC config are prepared for Docker Compose and managed PostgreSQL hosting.

## Repository layout

- `backend-spring/` — Spring Boot 3 (Java 21) REST API, Spring Security/JWT, Flyway migrations, tests, Dockerfile.
- `frontend/sih-operations/` — React + TypeScript + Vite operations frontend, Dockerfile, Nginx & Vercel configs.
- `ml/` — Active Python transport wrappers (`triage_api.py`, `referral_service.py`), frozen engines/models/datasets, and ML Dockerfiles.
- `.github/workflows/ci.yml` — CI workflow (backend Maven verify, frontend build, wrapper checks, frozen SHA-256 hash verification).
- `docker-compose.yml` & `.env.example` — Reproducible local stack configuration.
- `DEPLOYMENT.md` — Cloud deployment guide (Vercel + Neon + Railway).

Previous Flask/FastAPI prototype code is preserved in the backup repository history rather than this clean release tree.
