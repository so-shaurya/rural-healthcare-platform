# SIH Healthcare — Spring Boot Backend

This is the primary Spring Boot backend for the SIH Healthcare Platform.

## Implemented scope

- Java 21, Spring Boot 3.x, Maven.
- Layered package structure: controller → DTO → service → repository → PostgreSQL.
- PostgreSQL configuration through environment variables.
- Flyway-owned initial schema. Hibernate validates it and does not create or update production tables.
- Initial domain entities for users, patients, encounters, triage/condition results, doctor reviews, referrals, special cases, treatments, follow-ups, and audit logs.
- Actuator health endpoint at `/actuator/health`.
- JWT authentication, BCrypt password storage, RBAC, patient and encounter APIs.
- NORMAL workflow: triage adapter → manual condition → doctor review → referral ranking → referral confirmation → treatment → follow-up/closure.
- SPECIAL workflow: P1/P2/P3 classification → waiting priority queue → shared treatment/follow-up/closure.
- Python HTTP adapters around the frozen triage and referral engines; Java never imports or changes their model logic.
- OpenAPI at `/swagger-ui/index.html` and `/v3/api-docs`.
- H2-backed test profile to verify application context, Flyway schema, and repository/service persistence without local PostgreSQL.

## Deliberately out of scope

- Refresh tokens, password reset, account recovery, OAuth, push notifications, and predictive analytics.

## Frozen ML guarantee

This backend does not read, write, rename, move, retrain, or modify anything under `../ml/`. In particular, it does not change:

- `ml/SIH healthcare/second_test.py`
- `ml/SIH healthcare/artifacts/triage_safety_pipeline_v6.pkl`
- `ml/referral engine/referral_engine.py`
- `ml/referral engine/models/load_forecast_model.pkl`
- required referral CSV/data files

Future adapters must call those assets as black boxes and preserve the existing separation: triage inputs go only to triage; symptoms/condition remain independent until a server-side referral merger is created.

## Package layout

```text
src/main/java/org/sih/healthcare/
├── config/       # properties and future external-service configuration
├── controller/   # REST endpoints
├── dto/          # validated API input/output records
├── entity/       # JPA domain mapping
├── repository/   # Spring Data interfaces
├── service/      # transactional application logic
├── exception/    # API error handling
├── security/     # stateless JWT filter chain and user-details integration
└── ml/           # future frozen-engine adapter interfaces only
```

## PostgreSQL setup

Create a database and user, then set environment variables:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/sih_healthcare'
$env:DB_USERNAME = 'sih_user'
$env:DB_PASSWORD = 'use-a-secret-manager-in-production'
$env:APP_PORT = '8080'
```

ML adapter endpoints:

```powershell
$env:TRIAGE_ML_URL = 'http://127.0.0.1:8000'
$env:REFERRAL_ML_URL = 'http://127.0.0.1:8002'
$env:ML_CONNECT_TIMEOUT_MS = '2000'
$env:ML_READ_TIMEOUT_MS = '15000'
```

Flyway runs `src/main/resources/db/migration/V1__initial_schema.sql` at startup. Production schema evolution must happen through later Flyway migrations; do not switch `spring.jpa.hibernate.ddl-auto` to `update` or `create`.

## Run locally

```powershell
cd backend-spring
mvn spring-boot:run
```

Check health:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

## Test and build

```powershell
cd backend-spring
mvn test
mvn verify
```

Tests use H2 in PostgreSQL compatibility mode and execute Flyway migrations. They do not need PostgreSQL or ML assets.

## Authentication and authorization

Passwords are stored only as BCrypt hashes in the existing `users.password_hash` column. No API response includes a password or password hash. `POST /api/auth/register` and `POST /api/auth/login` return a short-lived signed JWT access token. Clients send it as `Authorization: Bearer <token>`; the stateless security filter validates it and loads the current user from the database for each request. Refresh tokens are intentionally not implemented in this phase.

`JWT_SECRET` is required outside the test profile and must be at least 32 bytes. `JWT_EXPIRATION_MS` controls access-token lifetime. Keep both out of source control. `CORS_ALLOWED_ORIGINS` defines allowed future-frontend origins.

Public registration accepts ASHA and DOCTOR only. ADMIN registration is rejected; administrator provisioning will be a protected operational function in a later phase.

| Endpoint | Access |
| --- | --- |
| `POST /api/auth/register` | Public; ASHA/DOCTOR only |
| `POST /api/auth/login` | Public |
| `GET /api/auth/me` | Any authenticated role |
| `POST /api/v1/patients` | ASHA or ADMIN |
| `GET /api/v1/patients/{externalId}` | ASHA, DOCTOR, or ADMIN |
| `POST /api/special/{encounterId}` | ASHA or ADMIN |
| `GET /api/special-queue` | ASHA, DOCTOR, or ADMIN |
| `POST /api/triage/{encounterId}` and `/api/condition/{encounterId}` | ASHA or ADMIN |
| `POST /api/doctor-review/{encounterId}`, `/api/referral/{encounterId}`, `/api/treatment/{encounterId}`, `/api/followup/{encounterId}` | DOCTOR or ADMIN |
| `/actuator/health` | Public |

## Operations query APIs

All list endpoints use Spring pagination parameters: `page`, `size`, and `sort` (for example, `?page=0&size=20&sort=createdAt,desc`). Responses use a consistent `PageResponse` with `content`, page metadata, and a `last` flag. They return DTOs only.

| Endpoint | Access | Purpose |
| --- | --- | --- |
| `GET /api/v1/patients?search=` | ASHA, DOCTOR, ADMIN | Paginated patient list/search by external ID or name |
| `GET /api/v1/encounters?flow=&status=` | ASHA, DOCTOR, ADMIN | Paginated encounter list filtered by NORMAL/SPECIAL and status |
| `GET /api/v1/encounters/{id}/detail` | ASHA, DOCTOR, ADMIN | Patient, encounter, available clinical records, treatment and follow-up history |
| `GET /api/v1/worklists/triage` | ASHA, ADMIN | NORMAL encounters still registered for triage |
| `GET /api/v1/worklists/condition` | ASHA, ADMIN | NORMAL triaged encounters awaiting condition entry |
| `GET /api/v1/worklists/doctor-review` | DOCTOR, ADMIN | NORMAL cases with triage and condition ready for review |
| `GET /api/v1/worklists/referral` | DOCTOR, ADMIN | Reviewed NORMAL cases requiring ranking |
| `GET /api/v1/encounters/{id}/triage-result` | ASHA, DOCTOR, ADMIN | Stored triage input/result and criticality |
| `GET /api/v1/encounters/{id}/doctor-review` | ASHA, DOCTOR, ADMIN | Stored doctor-review decision |
| `GET /api/v1/encounters/{id}/referral` | ASHA, DOCTOR, ADMIN | Stored referral payload/ranking/selection |
| `GET /api/v1/encounters/{id}/treatments` | ASHA, DOCTOR, ADMIN | Treatment history |
| `GET /api/v1/encounters/{id}/followups` | ASHA, DOCTOR, ADMIN | Follow-up history |
| `GET /api/v1/dashboard` | ASHA, DOCTOR, ADMIN | Counts calculated from persisted records only |
| `GET /api/admin/users?search=` | ADMIN | Paginated user administration list/search |
| `GET /api/admin/users/{id}` | ADMIN | User detail without password hash |
| `PATCH /api/admin/users/{id}` | ADMIN | Update an existing user's role and enabled state |

Public registration never creates ADMIN accounts. Administrative updates require an authenticated ADMIN and cannot disable or demote that administrator's own account. The dashboard deliberately reports only actual persisted counts; it does not manufacture clinical or performance statistics.

Unauthenticated protected requests receive JSON `401`; authenticated users without a permitted role receive JSON `403`.

## Triage integration

`POST /api/triage/{encounterId}` is available to ASHA and ADMIN. Its body is `{ "payload": { ...frozen-triage-input-fields } }`; the payload is passed unchanged through `TriageAdapter` to the configured Python HTTP service. A successful response contains the encounter ID, validated `RED`/`YELLOW`/`GREEN` criticality, and the frozen result JSON.

The endpoint only accepts a `NORMAL` encounter in `REGISTERED` state. It stores the submitted JSON and frozen result JSON in `triage_results`, then changes the encounter to `TRIAGED` atomically. Missing/invalid `final_class`, unavailable ML service, duplicate submission, and SPECIAL encounters fail without recording a successful triage result.

Set `TRIAGE_ML_URL` to the frozen wrapper base URL (legacy alias `TRIAGE_ML_SERVICE_URL` remains supported). The existing wrapper is started without modification from the ML directory using `python triage_api.py`; it exposes `POST /api/triage` and calls frozen `predict_patient(payload, bundle_path)`.

## External ML wrappers and dependency health

Spring never imports the frozen Python engines. It calls HTTP wrappers with bounded connection/read timeouts. A wrapper network error, timeout, or malformed response becomes a `503 Service Unavailable`; no successful triage or referral record is fabricated.

```powershell
python -m pip install -r "..\ml\SIH healthcare\requirements.txt"
python "..\ml\SIH healthcare\triage_api.py"       # http://127.0.0.1:8000/health

python -m pip install -r "..\ml\referral engine\requirements.txt"
python "..\ml\referral_service.py"                 # http://127.0.0.1:8002/health
```

Both wrappers expose `GET /health`. Actuator's `/actuator/health` includes an `mlServices` reachability contributor without running inference. The backend still starts with wrappers down, but its health is `DOWN` and ML-backed writes clearly fail until the wrapper is reachable.

## Condition and symptom workflow

`POST /api/condition/{encounterId}` accepts ASHA/ADMIN input with required `symptoms` and a required selected `suspectedCondition`. `GET /api/condition/{encounterId}` is available to ASHA, DOCTOR, and ADMIN. This follows the canonical project behavior: no trained condition model is supplied, so the stored mode is explicitly `validated_manual_output`, never an ML prediction and never a confidence score.

Condition submissions are separate from triage: they do not call the triage adapter, alter triage data, or change encounter status. The same encounter may be resubmitted to update its symptoms and selected condition, matching the canonical upsert behavior. SPECIAL encounters are rejected from this normal-flow endpoint.

## Authenticated doctor review

`POST /api/doctor-review/{encounterId}` is restricted to DOCTOR and ADMIN. The request may contain `reviewed`, `referralRequired`, and optional `notes`; the reviewer identity always comes from the JWT and is persisted for auditability. A review requires a NORMAL encounter with both a triage and condition result. Reviews upsert the existing record, matching the canonical workflow.

When `reviewed` is true (the canonical default), the encounter becomes `DOCTOR_REVIEWED`; when false, it becomes `AWAITING_REVIEW` and `referralRequired` is forced false. This endpoint does not call triage or referral engines, rank facilities, or alter triage/condition records. Referral ranking is a later stage.

## Referral generation and confirmation

`POST /api/referral/{encounterId}` is restricted to DOCTOR and ADMIN. It builds the canonical merger payload only from persisted NORMAL-encounter data: triage criticality, selected condition, completed doctor review, village ID, and arrival time. It never accepts client-supplied clinical inputs. The `ReferralAdapter` sends this payload with `top_k=3` to the configured referral service; the complete returned result and merger payload are stored as JSON, with status `RANKED` and encounter status `REFERRAL_RANKED`.

`POST /api/referral/{encounterId}/confirm` accepts only a facility ID returned by the stored ranking result (the recommendation or an alternative), then records `CONFIRMED` and moves the encounter to `REFERRAL_CONFIRMED`. SPECIAL/P1/P2/P3 encounters are explicitly excluded from normal ranking. The frozen referral engine, forecast model, and CSV files are not read or changed by Java; `ml/referral_service.py` is the transport wrapper and requires its Python dependencies.

## SPECIAL priority workflow

`POST /api/special/{encounterId}` accepts `pregnant`, `hasOtherDisease`, `privateDisease`, and optional disease-detail strings. It is for SPECIAL encounters only. The canonical classifier assigns P1 (pregnant plus either disease), P2 (pregnant only), or P3 (private/sensitive disease); pregnancy categories require a female patient. It upserts a `WAITING` queue item and moves the encounter to `SPECIAL_QUEUED`. `GET /api/special-queue` orders waiting cases by priority and then arrival time. SPECIAL cases bypass normal triage, condition, and referral ranking but can use the shared care endpoints.

## Observability and verification

`/actuator/health` is public and includes `mlServices` wrapper reachability without executing inference; `/actuator/health/liveness` supports container liveness probes. `/actuator/info` is available to authenticated callers. Local Maven tests run against H2 with Flyway and mock external ML adapters where necessary. Live ML adapter integration testing is opt-in via `-DliveMl=true` against running wrappers on ports 8000 and 8002. Live PostgreSQL server verification remains outstanding until tested against a real PostgreSQL instance or Docker Compose stack.

## Treatment and follow-up

`POST /api/treatment/{encounterId}` is DOCTOR/ADMIN-only and accepts required treatment `notes`; the clinician is derived from JWT and the encounter becomes `IN_TREATMENT`. `POST /api/followup/{encounterId}` is also DOCTOR/ADMIN-only and creates a new follow-up with optional outcome/notes and `OPEN`, `COMPLETED`, or `CLOSED` status. It moves the encounter to `FOLLOWUP`, or `CLOSED` when the follow-up status is `CLOSED`. These canonical common-care endpoints work for both NORMAL and SPECIAL encounters and do not add referral prerequisites.

```powershell
$registration = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/register -ContentType application/json -Body '{"name":"Asha Worker","email":"asha@example.org","password":"a-long-password","role":"ASHA"}'
$token = $registration.accessToken
Invoke-RestMethod -Headers @{ Authorization = "Bearer $token" } -Uri http://localhost:8080/api/auth/me
```
