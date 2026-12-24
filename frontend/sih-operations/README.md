# SIH Care Operations Frontend

Separate React/TypeScript frontend for the Spring backend. The legacy `frontend/sahayata-html` prototype is unchanged.

## Run

```powershell
cd frontend/sih-operations
npm install
Copy-Item .env.example .env
npm run dev
```

Set `VITE_API_BASE_URL` to the Spring API origin (normally `http://localhost:8080`). Start the backend separately with its PostgreSQL environment variables.

## Scope

- JWT login, protected workspace and role-aware navigation.
- Real patient lookup/registration, encounter creation, special queue, and clinical workspace forms.
- Forms call only documented Spring API endpoints; no clinical values, rankings, or statistics are fabricated.
- A backend list/worklist API does not exist yet, so dashboards intentionally provide operational entry points instead of invented counts.
- Swagger is available from the backend at `/swagger-ui/index.html`.
