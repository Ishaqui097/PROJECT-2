# FORZA-CRM

FORZA-CRM is a modular monolith with an independently deployable Next.js frontend, Java/Spring Boot API and PostgreSQL database. The existing workspace includes authentication, tenant-scoped CRM records, sales workflows, reporting, marketing, automation and AI foundations. FORZA Mail adds a connected Google/Microsoft mailbox with provider-backed actions; limits and external configuration are listed below.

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
Set-Location 'C:\PROJECT 2\forza-crm\backend'
mvn spring-boot:run
```

The local profile seeds a clearly named local organization, one local owner membership and no contact/company records. The signing key stays in that terminal; regenerate it after restarting the backend. Do not enable this profile outside a developer machine.

Check API liveness:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Start the frontend in another terminal:

```powershell
Set-Location 'C:\PROJECT 2\forza-crm\frontend'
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
Set-Location 'C:\PROJECT 2\forza-crm\frontend'
npm.cmd run lint
npm.cmd run build
npx.cmd playwright install chromium
npm.cmd run test:e2e
```

```powershell
Set-Location 'C:\PROJECT 2\forza-crm\backend'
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

1. Foundation, tenant boundaries and authentication.
2. CRM records: contacts, companies, leads, deals, activities and reporting.
3. Mail provider rollout: secure OAuth, mailbox reliability, native draft/thread workflows, push sync and attachment retrieval.
4. CRM communication history, privacy controls and configurable email association.
5. Permission-aware AI email assistance, approvals and audited actions.
6. Production hardening, performance, observability, backup/retention, and broader provider testing.

## FORZA Mail (Google Gmail and Microsoft 365)

Mail is a connected-provider client. It does not create a local fake mailbox. OAuth client credentials are optional for the rest of the CRM, but both provider apps and an encryption key must be configured before Mail account connection works.

### Backend environment

Set these variables in the Spring Boot backend environment or your secret manager. Do not put provider client secrets in the frontend `.env.local`, expose them with `NEXT_PUBLIC_`, or commit them:

| Variable | Purpose |
| --- | --- |
| `MAIL_TOKEN_ENCRYPTION_KEY` | Base64 encoding of exactly 32 random bytes; AES-256-GCM encrypts provider refresh tokens at rest |
| `GOOGLE_MAIL_CLIENT_ID`, `GOOGLE_MAIL_CLIENT_SECRET` | Google OAuth web application credentials |
| `GOOGLE_MAIL_REDIRECT_URI` | Must exactly match the Google OAuth redirect URI; local default is `http://localhost:8080/api/v1/mail/oauth/callback/GOOGLE` |
| `MICROSOFT_MAIL_CLIENT_ID`, `MICROSOFT_MAIL_CLIENT_SECRET` | Microsoft Entra app registration credentials |
| `MICROSOFT_MAIL_TENANT_ID` | Entra tenant ID or `common` for the app's configured account types |
| `MICROSOFT_MAIL_REDIRECT_URI` | Must exactly match the Entra Web redirect URI; local default is `http://localhost:8080/api/v1/mail/oauth/callback/MICROSOFT` |
| `FRONTEND_BASE_URL` | Frontend destination after provider authorization; local default is `http://localhost:3000` |

Generate an encryption key in PowerShell and keep it in the backend environment (use the same value after every restart):

```powershell
$keyBytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Fill($keyBytes)
[Convert]::ToBase64String($keyBytes)
```

### Google setup

1. In Google Cloud Console, create/select a project and enable **Gmail API**.
2. Configure the OAuth consent screen and add the users who will test the app. Gmail scopes are sensitive/restricted; Google may require verification before external users can authorize.
3. Create an OAuth client of type **Web application**.
4. Add the exact redirect URI from `GOOGLE_MAIL_REDIRECT_URI` to **Authorized redirect URIs**. For local development, use the localhost URI above. Production must use the public HTTPS backend callback URL.
5. Set `GOOGLE_MAIL_CLIENT_ID` and `GOOGLE_MAIL_CLIENT_SECRET` only in the backend environment.

The implementation requests `openid`, `email`, `profile`, Gmail `modify`, and Gmail `send` scopes so it can read/sync folders, update read/star/folder state, and send messages.

### Microsoft setup

1. In Microsoft Entra admin center, register an application and choose the supported account types for your organization.
2. Add a **Web** redirect URI exactly equal to `MICROSOFT_MAIL_REDIRECT_URI`.
3. Create a client secret and add delegated Microsoft Graph permissions `User.Read`, `Mail.ReadWrite`, and `Mail.Send`; grant tenant consent if your policy requires it.
4. Set `MICROSOFT_MAIL_CLIENT_ID`, `MICROSOFT_MAIL_CLIENT_SECRET`, and the tenant ID in the backend environment.

### Mail behavior and current limits

Mail accounts are private to the connecting CRM user within their organization. OAuth state is single-use, short-lived, and hashed in PostgreSQL. Refresh tokens are encrypted with AES-256-GCM, never returned to the browser, and are deleted when the user disconnects. Synced message bodies/headers are cached in PostgreSQL for mailbox search and CRM context; apply managed-database encryption, backups, retention, and access policies appropriate for customer email data.

Inbox, Starred, Sent, Drafts, Archive, Spam, and Trash views sync from the provider when opened or refreshed. Compose sends through the selected provider and supports To/CC/BCC, replies/forwards, and attachments up to 15 MB total; Microsoft attachments are capped at 2.5 MB per file until upload-session support is added. Sync currently caches at most the latest 100 Gmail or 75 Microsoft messages in the selected folder per refresh. Read/unread, star, archive, spam, and trash changes call the provider API. Matching sender email addresses link incoming messages to CRM contacts and add a contact timeline event. Users can link an email to a tenant-owned Contact, Company, Lead, or Deal and open the linked CRM record.

When `AI_API_KEY` is configured, Mail can summarize a selected email, identify evidence-backed sales signals/objections, suggest a next action, and draft a reply using its cached email text and linked contact context. AI content is presented for review; Mail does not send it or change CRM records automatically. AI requests are audited without saving email content in the audit event. AI assistance is unavailable until the backend AI provider is configured.

This initial integration uses foreground/provider polling on mailbox open and manual refresh; Gmail/Graph push notifications and a background incremental sync worker are not enabled yet. Drafts can be viewed from the provider, but editing/autosaving drafts, conversation-level thread display, incoming attachment download, custom labels/folders, signatures/templates, scheduled send, in-app delivery notifications, and email analytics are not implemented yet. AI does not create CRM tasks, notes, activities, or record updates. Microsoft reply/forward currently submits a provider-sent message but does not guarantee provider-native conversation threading. Do not use this version for regulated or production mail until those controls and workflows have been verified.

After setting provider credentials and the encryption key, restart Spring Boot and sign into FORZA-CRM. Open **Mail**, choose **Connect Google** or **Connect Microsoft**, approve provider access, and use Sync to load the mailbox. If authorization returns to Mail with an error, check the backend logs and exact redirect URI, scope consent, tenant/account type, and secret values.

The Flyway migration `V11__mail_connections_and_messages.sql` creates account, one-time OAuth state, and user-scoped message cache tables. Backend tests: `mvn test`. Frontend checks: `npm.cmd run lint`, `npm.cmd run build`, and `npm.cmd run test:e2e -- tests/workspace.spec.js --workers=1`.
