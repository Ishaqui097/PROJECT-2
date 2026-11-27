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
- **Status**: Planned (Next)
- **Planned Scope**: Lead CRUD, search/filter/sort/pagination, source/status/owner/priority, qualification, duplicate detection, bulk actions, import foundation, and lead conversion into Contact + Company + Deal.
- **Dependencies**: Phase 1, Phase 2

## Phase 4 — Deals & Sales Pipelines
- **Status**: Planned
- **Planned Scope**: Deal CRUD, multiple pipelines, configurable stages, amount/currency/probability/expected close date, Kanban + list views, stage movement, forecasting & pipeline analytics foundations.
- **Dependencies**: Phase 2, Phase 3

## Phase 5 — Activities
- **Status**: Planned
- **Planned Scope**: Unified Tasks, Meetings, Calls, Follow-ups, Reminders, due dates, owners, priority, overdue/upcoming/completed views, associations with Contacts/Companies/Leads/Deals.
- **Dependencies**: Phase 2, Phase 3, Phase 4

## Phase 6 — Dashboard
- **Status**: Planned
- **Planned Scope**: Real database-backed widgets (My tasks, upcoming meetings, follow-ups, leads/deals/pipeline overview, recent contacts/companies/activities, overdue tasks, conversion & performance metrics).
- **Dependencies**: Phase 2, Phase 3, Phase 4, Phase 5

## Phase 7 — Global Search & Saved Views
- **Status**: Planned
- **Planned Scope**: Unified permission-aware search across Contacts, Companies, Leads, Deals, Activities; advanced filters, saved searches, and saved views.
- **Dependencies**: Phase 2–5

## Phase 8 — Reports & Analytics
- **Status**: Planned
- **Planned Scope**: Real data reports (Lead, Contact, Company, Deal, Pipeline, Sales performance, Conversion, Activity, Forecasting), date-range filters, charts, and exports.
- **Dependencies**: Phase 2–6

## Phase 9 — AI Assistant
- **Status**: Planned
- **Planned Scope**: Permission-aware contextual AI assistant using authorized backend tools, input validation, confirmation for consequential actions, prompt-injection protection, and audit logging.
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
