# FORZA-CRM

FORZA-CRM is a modular monolith with an independently deployable Next.js frontend, Java/Spring Boot API and PostgreSQL database. Phase 1 established the foundation. **Phase 2 implements tenant-scoped Contacts and Companies.** Leads, deals, activities and AI are still planned and are not presented as working modules.

## Structure

```text
frontend/   Next.js App Router, React, JavaScript, Tailwind CSS, Playwright
backend/    Spring Boot REST API, Java 17, Spring Security, JPA, Flyway, JUnit 5, Testcontainers
docker-compose.yml  Local PostgreSQL only
```

The backend is organized by feature. Tenant-owned records include an organization foreign key, and every read/write resolves the authenticated user's active organization membership in the backend. Company associations are constrained to the same organization by PostgreSQL.

## Requirements

- Node.js 20.9+ and npm
- Java 17 and Maven 3.9+
- Docker Desktop with Compose, or PostgreSQL 17

## Local setup (PowerShell)

From this directory:

```powershell
Copy-Item .env.example .env
```

Edit `.env`; choose a private database password and use the same value for `POSTGRES_PASSWORD` and `DATABASE_PASSWORD`. Production/staging should configure `JWT_ISSUER_URI` and `JWT_JWK_SET_URI` to an OIDC provider issuing signed access tokens with `sub` and an `organization_id` UUID claim. Identity-provider provisioning and the production login flow are not bundled.

Start PostgreSQL:

```powershell
docker compose up -d postgres
docker compose ps
```

For local development, the backend has an explicit local-only JWT issuer and workspace seed. Generate an ephemeral signing key in the backend terminal and start the API with the `local` profile. This development session endpoint is absent from non-local profiles and the API binds to loopback:

```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:FORZA_LOCAL_JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:DATABASE_USERNAME = 'forza'
$env:DATABASE_PASSWORD = 'your-local-database-password'
Set-Location 'C:\PROJECT 2\NEW CRM\backend'
mvn spring-boot:run
```

The local profile seeds a clearly named local organization, one local owner membership and no contact/company records. The signing key stays in that terminal; regenerate it after restarting the backend. Do not enable this profile outside a developer machine.

Check API liveness:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Start the frontend in another terminal:

```powershell
Set-Location 'C:\PROJECT 2\NEW CRM\frontend'
Copy-Item .env.example .env.local
npm.cmd install
npm.cmd run dev
```

Open <http://localhost:3000>. In development, `LOCAL_AUTH_ENABLED=true` shows a Local sign in button; the Next.js server obtains the short-lived local API token and stores it in an HttpOnly cookie. Browser CRM requests go through a path allow-listed Next.js server proxy; the backend origin and token are not exposed to client JavaScript. The API health indicator checks `/actuator/health`.

## Environment variables

| Name | Purpose |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Local Compose database settings |
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Backend JDBC connection |
| `SERVER_PORT` | Backend port, default 8080 |
| `JWT_ISSUER_URI`, `JWT_JWK_SET_URI` | JWT issuer validation and signing keys |
| `FORZA_LOCAL_JWT_SECRET` | Random Base64 signing key for the `local` profile only; generate at startup, do not commit |
| `CORS_ALLOWED_ORIGINS` | Exact allowed browser origins, comma-separated |
| `BACKEND_API_URL` | Private server-side frontend API origin |
| `LOCAL_AUTH_ENABLED` | Shows the local sign-in control only in Next.js development mode |

Never commit `.env` files. Do not prefix secrets with `NEXT_PUBLIC_`.

## Verification

```powershell
Set-Location 'C:\PROJECT 2\NEW CRM\frontend'
npm.cmd run lint
npm.cmd run build
npx.cmd playwright install chromium
npm.cmd run test:e2e
```

```powershell
Set-Location 'C:\PROJECT 2\NEW CRM\backend'
mvn test
```

The live CRM E2E test uses the real API and database, with no mocked records. Start PostgreSQL and the backend in the `local` profile, then run:

```powershell
$env:FORZA_RUN_CRM_E2E = 'true'
npm.cmd run test:e2e -- --workers=1
```

Without that explicit flag, the CRUD E2E test is reported as skipped; the workspace/navigation smoke test still runs. Backend persistence tests use PostgreSQL Testcontainers and are skipped when Docker is unavailable. Java 17, Maven and Docker are required to run them.

## Contacts and Companies API

All routes require a signed bearer token whose `sub` is an active user and whose `organization_id` identifies an active membership. APIs return DTOs rather than JPA entities. List endpoints return `{ content, page, size, totalElements, totalPages, first, last }`; `page` is zero-based and `size` is limited to 1 to 100.

| Method | Endpoint | Purpose |
| --- | --- | --- |
| `GET` | `/api/v1/contacts?q=&status=&companyId=&page=&size=&sort=&direction=` | Search/filter/sort/page contacts |
| `POST` | `/api/v1/contacts` | Create a contact (201 + `Location`) |
| `GET` | `/api/v1/contacts/{id}` | Read a contact |
| `PUT` | `/api/v1/contacts/{id}` | Update a contact |
| `DELETE` | `/api/v1/contacts/{id}` | Delete a contact (manager role or above) |
| `GET` | `/api/v1/companies?q=&industry=&status=&page=&size=&sort=&direction=` | Search/filter/sort/page companies |
| `POST` | `/api/v1/companies` | Create a company (201 + `Location`) |
| `GET` | `/api/v1/companies/{id}` | Read a company |
| `PUT` | `/api/v1/companies/{id}` | Update a company |
| `DELETE` | `/api/v1/companies/{id}` | Delete an unassociated company (manager role or above) |
| `GET` | `/api/v1/companies/{id}/contacts?q=&status=&page=&size=&sort=&direction=` | List the company's tenant-scoped contacts |

Sort fields are allow-listed. Contact searches cover name, email, phone, job title and company; company searches cover name, industry and website. A supplied contact email is unique per organization. A company with contacts returns `409 Conflict`; reassign or delete those contacts first. Validation and errors use a consistent JSON envelope with status, code, message and field errors.

## Security foundations and limits

- Production Spring Security validates bearer JWTs against the configured issuer and JWKS; identity provisioning and production login, password and MFA flows still require an OIDC provider.
- The local-only developer session uses an ephemeral HMAC key, loopback binding and a fixed local owner; it is disabled outside the local Spring profile.
- Session and CRM APIs verify active membership, user and organization in PostgreSQL. Read-only members cannot write; only owner/admin/manager can delete.
- Database constraints establish organization/user/membership integrity, unique identity subjects, same-organization company/contact associations and valid statuses.
- Flyway owns schema changes; Hibernate runs in `validate` mode.
- Production login/cookie issuance, audit-event persistence, rate limiting, backup/restore, key rotation and broader RBAC policy evaluation remain future work. This product is not production-ready by itself.

## Deployment direction

Deploy the Next.js application independently (for example, Vercel), the Spring Boot JAR on a Java-capable service and PostgreSQL as a managed database. Keep environments and identity-provider clients separate, store secrets in host secret managers, use HTTPS, and run Flyway in a controlled deployment step.

## Roadmap

1. Foundation (complete).
2. Contacts and companies (current): tenant-scoped persistence, APIs, UI and database-backed tests.
3. Leads and qualification.
4. Deals and sales pipelines.
5. Activities, tasks and contextual notes.
6. Action-oriented dashboard, reporting, search and notifications.
7. Permission-aware AI assistance and workflow automation.
8. Communications, integrations, customization and production hardening.
