# FORZA-CRM — Product Roadmap & Phase Tracker

This document tracks the 15-phase incremental build of **FORZA-CRM** (Next.js App Router + Java/Spring Boot + PostgreSQL/Flyway).

---

## Phase 1 — Foundation
- **Status**: Completed
- **Implemented**:
  - Application architecture (Next.js App Router frontend, Spring Boot modular monolith backend, PostgreSQL + Flyway).
  - Authentication & onboarding (`signup`, `login`, `logout`, `forgot-password`, `reset-password`, 3-step `onboarding` wizard, `local` dev session).
  - Organization/workspace isolation (`organizations`, `app_users`, `organization_memberships`, `auth_sessions`, `TenantContext`, `TenantAccessService`).
  - Application shell, sidebar navigation, topbar with user initial + last name (`S. Ishaqui`), and backend health indicator.
- **Dependencies**: None
- **Known Issues**: None
- **Verification**: `AuthServiceTest` (6/6), `OnboardingServiceTest` (4/4), `SessionServiceTest` (3/3), `workspace.spec.js`

---

## Phase 2 — Contacts & Companies
- **Status**: Completed (Audited)
- **Implemented**:
  - **Database**: Flyway `V2__contacts_and_companies.sql` and `V4__phase2_contacts_companies_enhancements.sql` (`companies`, `contacts`, `contact_timeline_events`, cross-org composite FK `contacts_company_same_organization`, unique email per org `contacts_org_email_uq`).
  - **Contacts**: Create, list, search, filter (status, company), sort, server-side pagination, edit, delete with confirmation, required `firstName`/`lastName` validation (frontend & backend), duplicate email detection (`409 Conflict`), owner assignment, and real chronological `GET /api/v1/contacts/{id}/timeline`.
  - **Companies**: Create, list, search, filter (status, industry), sort, server-side pagination, `contactCount`, `createdAt`, `phone`, `address`, `ownerSubject`, edit, delete protection (`409 Conflict` when contacts are linked).
  - **Relationships**: Associate existing contacts with a company (`POST /api/v1/companies/{id}/contacts/{contactId}`) and unlink (`DELETE /api/v1/companies/{id}/contacts/{contactId}`) from the Company profile.
- **Outstanding**:
  - Live Testcontainers run (`ContactsPersistenceIntegrationTest`) requires Docker Desktop daemon running on host.
- **Dependencies**: Phase 1
- **Known Issues**: None (fixed `lower(bytea)` PostgreSQL query bug, empty search loading state hang, and missing form placeholders).
- **Verification**: `ContactServiceTest` (4/4), `CompanyServiceTest` (2/2), `eslint` (0 errors), `next build` (passed), Playwright live E2E (`4/4` passed: `auth-onboarding.e2e.spec.js`, `contacts-companies.e2e.spec.js`, `workspace.spec.js`), live API health `UP`.

---

## Phase 3 — Leads Management
- **Status**: Completed
- **Implemented**:
  - **Database**: Flyway `V5__leads_management.sql` (`leads` table with `status`, `priority`, `score`, `converted_contact_id`, `converted_company_id`, `leads_org_email_uq`, and cross-org company FK).
  - **Backend**: `LeadController`, `LeadService`, `LeadRepository`, `Lead`, DTOs (`LeadRequest`, `LeadResponse`, `LeadConvertRequest`, `LeadConvertResponse`) with auto-scoring, duplicate email detection (`409 Conflict`), and duplicate-free conversion to Contact + Company + Contact timeline event.
  - **Frontend**: `/leads` list workspace (search, status/priority filters, sorting, pagination, count), `/leads/[id]` profile with Edit, Delete, and Convert Lead modal, and sidebar navigation enabled.
- **Dependencies**: Phase 1, Phase 2
- **Known Issues**: None
- **Verification**: `LeadServiceTest` (3/3), `leads.e2e.spec.js` (passed against live backend/PostgreSQL).

## Phase 4 — Deals & Sales Pipelines
- **Status**: Completed
- **Implemented**: Flyway `V7` (`deals`), `DealController`/`DealService`/`DealRepository`, Kanban pipeline board + list view, stage movement, weighted forecasting, loss reasons, and `/deals` + `/deals/[id]` UI.
- **Dependencies**: Phase 2, Phase 3

## Phase 5 — Activities
- **Status**: Completed
- **Implemented**: Flyway `V7` (`activities`), `ActivityController`/`ActivityService`/`ActivityRepository`, tasks/calls/meetings/follow-ups, overdue tracking, 1-click completion, associations with Contacts/Companies/Deals, and `/activities` UI.
- **Dependencies**: Phase 2, Phase 3, Phase 4

## Phase 6 — Dashboard
- **Status**: Completed
- **Implemented**: `DashboardController` (`/api/v1/dashboard/summary`) and live database-driven `DashboardWorkspace` (`/`): pipeline value, weighted forecast, won revenue, contact/company/lead totals, open/overdue activities, recent deals, and upcoming activities.
- **Dependencies**: Phase 2, Phase 3, Phase 4, Phase 5

## Phase 7 — Global Search & Saved Views
- **Status**: Partially Completed
- **Implemented**: `GlobalSearchController` (`/api/v1/search`) and `/search` UI searching across Contacts, Companies, Leads, Deals, and Activities.
- **Outstanding**: Saved searches/views persistence.
- **Dependencies**: Phase 2–5

## Phase 8 — Reports & Analytics
- **Status**: Planned
- **Planned Scope**: Real data reports (Lead, Contact, Company, Deal, Pipeline, Sales performance, Conversion, Activity, Forecasting), date-range filters, charts, and exports.
- **Dependencies**: Phase 2–6

## Phase 9 — AI Assistant
- **Status**: Completed (Core)
- **Implemented**: `AiController`, `AiAssistantService`, `AiCrmToolsService` (Contacts, Companies, Leads, Deals, Activities), `AiProviderClient` (Gemini/OpenAI + grounded CRM fallback), `ai_audit_logs`, and topbar `AiAssistantDrawer`.
- **Dependencies**: Phase 2–8

## Phase 10 — Automation & Workflow Engine
- **Status**: Planned
- **Planned Scope**: Trigger-based & date-based workflows, conditions, actions (tasks, notifications, assignments), enable/disable, execution logs, safeguards.
- **Dependencies**: Phase 3–5

## Phase 11 — Integrations
- **Status**: Planned
- **Planned Scope**: Email, Calendar, Google/Microsoft, webhooks, external APIs, data import/export with secure secret handling.
- **Dependencies**: Phase 1–5

## Phase 12 — Collaboration
- **Status**: Planned
- **Planned Scope**: Team members, roles, record assignment, sharing controls, notifications, mentions, comments, activity visibility.
- **Dependencies**: Phase 1–5

## Phase 13 — Customization
- **Status**: Planned
- **Planned Scope**: Custom fields/types, custom layouts, configurable views, custom statuses/pipelines, field-level validation, user preferences.
- **Dependencies**: Phase 2–4

## Phase 14 — Advanced Intelligence
- **Status**: Planned
- **Planned Scope**: Predictive insights, lead scoring, deal risk analysis, sales forecasting, relationship intelligence, next-best-action recommendations.
- **Dependencies**: Phase 6, Phase 8, Phase 9

## Phase 15 — Production Readiness
- **Status**: Planned
- **Planned Scope**: Full security/auth/isolation audit, performance & DB optimization, rate limiting, backups/recovery, monitoring, regression/accessibility testing, deployment docs.
- **Dependencies**: All prior phases
