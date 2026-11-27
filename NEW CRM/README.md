# FORZA-CRM

FORZA-CRM is being developed as a modular monolith with an independently deployable Next.js frontend, Java/Spring Boot API and PostgreSQL database. This repository is at **Phase 1: Foundation**. CRM modules shown as planned in the workspace are not yet functional features.

## Structure

```text
frontend/   Next.js App Router, React, JavaScript, Tailwind CSS, Playwright
backend/    Spring Boot REST API, Java 17, Spring Security, JPA, Flyway, JUnit 5
docker-compose.yml  Local PostgreSQL only
```

The backend is organized by feature. Tenant-owned records must always include an organization foreign key, and every query/write must be scoped to an organization with an active membership verified by the backend.

## Requirements

- Node.js 20.9+ and npm
- Java 17 and Maven 3.9+
- Docker Desktop with Compose, or PostgreSQL 17

## Local setup (PowerShell)

From this directory:

```powershell
Copy-Item .env.example .env
```

Edit `.env`; choose a private database password and use the same value for `POSTGRES_PASSWORD` and `DATABASE_PASSWORD`. Configure `JWT_ISSUER_URI` and `JWT_JWK_SET_URI` to an OIDC provider issuing signed access tokens with `sub` and an `organization_id` UUID claim. No identity provider is bundled in this phase.

Start PostgreSQL:

```powershell
docker compose up -d postgres
docker compose ps
```

Start the backend in a new terminal (Spring Boot does not automatically load the Compose `.env` file):

```powershell
$env:DATABASE_USERNAME = 'forza'
$env:DATABASE_PASSWORD = 'your-local-database-password'
$env:JWT_ISSUER_URI = 'https://your-identity-provider/'
$env:JWT_JWK_SET_URI = 'https://your-identity-provider/.well-known/jwks.json'
Set-Location 'C:\PROJECT 2\NEW CRM\backend'
mvn spring-boot:run
```

Check API liveness:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Start the frontend in another terminal:

```powershell
Set-Location 'C:\PROJECT 2\NEW CRM\frontend'
npm.cmd install
npm.cmd run dev
```

Open <http://localhost:3000>. The server-rendered status indicator checks the backend health endpoint through `BACKEND_API_URL`, which remains server-side. For independent deployment, set that variable on the frontend host and `CORS_ALLOWED_ORIGINS` on the API host.

## Environment variables

| Name | Purpose |
| --- | --- |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Local Compose database settings |
| `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` | Backend JDBC connection |
| `SERVER_PORT` | Backend port, default 8080 |
| `JWT_ISSUER_URI`, `JWT_JWK_SET_URI` | JWT issuer validation and signing keys |
| `CORS_ALLOWED_ORIGINS` | Exact allowed browser origins, comma-separated |
| `BACKEND_API_URL` | Private server-side frontend API origin |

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

Backend/database execution requires Java, Maven, PostgreSQL and an OIDC provider; Playwright requires Chromium. Add isolated PostgreSQL integration tests before implementing CRM writes.

## Security foundations and limits

- Spring Security validates bearer JWTs against the configured issuer and JWKS; identity provisioning and password/MFA flows are delegated to an OIDC provider and are not bundled.
- The session API verifies active membership, user and organization in PostgreSQL. Future endpoints must enforce role permissions and tenant scope server-side.
- Database constraints establish organization/user/membership integrity, unique identity subjects and valid roles/statuses.
- Flyway owns schema changes; Hibernate runs in `validate` mode.
- Write APIs, audit-event persistence, rate limiting, backup/restore, key rotation and full RBAC policy evaluation remain future work. This foundation is not production-ready by itself.

## Deployment direction

Deploy the Next.js application independently (for example, Vercel), the Spring Boot JAR on a Java-capable service and PostgreSQL as a managed database. Keep environments and identity-provider clients separate, store secrets in host secret managers, use HTTPS, and run Flyway in a controlled deployment step.

## Roadmap

1. Foundation (current).
2. Contacts and companies with tenant-scoped APIs and database-backed tests.
3. Leads and qualification.
4. Deals and sales pipelines.
5. Activities, tasks and contextual notes.
6. Action-oriented dashboard, reporting, search and notifications.
7. Permission-aware AI assistance and workflow automation.
8. Communications, integrations, customization and production hardening.
