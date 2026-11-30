# Architecture, Database Design & Implementation Plan (Draft for Approval)

## 1. Ambiguities / assumptions (please confirm)
1. Single company (one owner org) vs multi-tenant? **Assume single tenant, multi-department org tree.**
2. Contract types: owner-side only (we are the owner paying contractors/suppliers)? **Assume yes** (partner = contractor/supplier/consultant).
3. Currency: single currency per contract, ISO code stored; no FX conversion in MVP.
4. Approval workflow: configurable linear multi-step chains per entity type (contract, change order, payment, settlement); no parallel/conditional branches in MVP.
5. Payments: progress payments with retention %, advance payment recovery; tax (VAT) as a rate per payment.
6. Document storage: local private volume (abstracted behind `FileStorage` interface; S3 later). Max size 50 MB.
7. Authentication: username/password with JWT (access + refresh), BCrypt. SSO later.
8. Spring Boot version: 3.5.x (current supported 3.x line, Java 21).
9. Language: UI English first, i18n-ready (vue-i18n).

## 2. Architecture
Modular monolith, package-by-feature under `com.example.ccm`:

```
<module>/
  api/            controllers, request/response DTOs
  application/    use-case services (@Transactional), mappers
  domain/         entities, value objects, state machines, domain rules
  infrastructure/ Spring Data repositories, storage adapters
shared/           security, error handling, audit base entity, Money, OpenAPI config
```
Rules: modules talk via application-service interfaces or domain events (Spring `ApplicationEventPublisher`), never other modules' repositories. Enforced with ArchUnit tests.

## 3. Modules and dependencies
| Module | Depends on |
|---|---|
| identity (org, users, roles) | shared |
| project | identity |
| partner | shared |
| contract | project, partner, identity, approval, document |
| approval | identity (publishes events; target modules subscribe) |
| document | identity (generic attachment by entity type/id) |
| changeorder | contract, approval |
| payment | contract, changeorder, approval |
| settlement | contract, changeorder, payment, approval |
| audit/reporting | listens to all (read side) |

## 4. Security
- RBAC roles: ADMIN, PROJECT_MANAGER, CONTRACT_MANAGER, FINANCE, APPROVER, VIEWER.
- Resource-level: `project_member` grants access to a project and its contracts; checked in application services via a `ProjectAccessPolicy`.
- Approved/active financial records are immutable; changes only via change orders (new rows), corrections via reversal records. Optimistic locking (`@Version`) on mutable aggregates.
- Secrets via environment variables / `.env` (not committed).

## 5. Contract lifecycle
`DRAFT → PENDING_APPROVAL → APPROVED → ACTIVE → COMPLETED → SETTLED`; also `REJECTED` (back to DRAFT), `TERMINATED`. Contract current value = original amount + sum of APPROVED change orders (computed, never overwritten).
Payment: `DRAFT → PENDING_APPROVAL → APPROVED → PAID` (or `REJECTED`/`VOIDED`). Rule: cumulative approved payments ≤ current contract value (minus retention).

## 6. Initial database schema (Flyway, MySQL 8.4, InnoDB, utf8mb4)
Common columns: `id BIGINT PK AUTO_INCREMENT`, `version BIGINT`, `created_at`, `created_by`, `updated_at`, `updated_by`. Money: `DECIMAL(19,2)`.

- **V1 identity**: `org_unit(id, parent_id, name, code)`, `app_user(id, username UQ, password_hash, full_name, email, org_unit_id, enabled)`, `role(id, code UQ)`, `user_role(user_id, role_id)`
- **V2 project**: `project(id, code UQ, name, status, owner_org_unit_id, start_date, end_date, budget DECIMAL)`, `project_member(project_id, user_id, project_role)`
- **V3 partner**: `business_partner(id, code UQ, name, type, tax_no UQ, contact_name, phone, email, address, status)`, `partner_bank_account(id, partner_id, bank_name, account_no, account_name)`
- **V4 contract**: `contract(id, contract_no UQ, project_id, partner_id, title, type, status, currency, original_amount, retention_rate, advance_rate, signed_date, start_date, end_date)`, `contract_item(id, contract_id, line_no, description, unit, quantity, unit_price, amount)`
- **V5 approval**: `approval_template(id, entity_type, name, active)`, `approval_template_step(id, template_id, step_no, approver_role/approver_user_id)`, `approval_instance(id, entity_type, entity_id, template_id, status, current_step, submitted_by)`, `approval_task(id, instance_id, step_no, assignee_id, status, decision, comment, decided_at)`
- **V6 document**: `document(id, entity_type, entity_id, name, category, current_version_no)`, `document_version(id, document_id, version_no, storage_key, file_name, content_type, size_bytes, sha256, uploaded_by)`
- **V7 changeorder**: `change_order(id, co_no UQ, contract_id, reason, status, amount_delta, schedule_days_delta)`
- **V8 payment**: `payment_application(id, pay_no UQ, contract_id, period_from, period_to, gross_amount, retention_amount, advance_deduction, tax_amount, net_amount, status, paid_date)`
- **V9 settlement**: `final_settlement(id, contract_id UQ, final_amount, total_paid, retention_released, status, settled_date)`
- **V10 audit**: `audit_log(id, occurred_at, actor_id, action, entity_type, entity_id, before_json, after_json, ip)` (append-only; no UPDATE/DELETE grants in prod)

## 7. MVP REST API (`/api/v1`, OpenAPI at `/swagger-ui`)
- Auth: `POST /auth/login`, `POST /auth/refresh`, `GET /auth/me`
- Users: `GET/POST /users`, `PUT /users/{id}`, `POST /users/{id}/roles`; `GET/POST /org-units`
- Projects: `GET/POST /projects`, `GET/PUT /projects/{id}`, `POST/DELETE /projects/{id}/members`
- Partners: `GET/POST /partners`, `GET/PUT /partners/{id}`
- Contracts: `GET/POST /contracts`, `GET/PUT /contracts/{id}` (DRAFT only), `POST /contracts/{id}/submit`
- Approvals (slice 2): `GET /approvals/tasks/mine`, `POST /approvals/tasks/{id}/approve|reject`
- Later: `/documents`, `/change-orders`, `/payments`, `/settlements`, `/reports/*`, `/audit-logs`
- Errors: RFC 7807 problem+json; pagination via `page,size,sort`.

## 8. Tech/infra
Maven multi-concern single module, Flyway, Testcontainers MySQL, Docker Compose (mysql, backend, frontend+Nginx), frontend: Vue 3 + TS + Vite + Element Plus + Pinia + vue-router + axios; Playwright e2e later. ADRs in `docs/adr/`.

## 9. Phased plan
0. Scaffold: repo layout, Docker Compose, CI build, ADR-001 (modular monolith), ADR-002 (money/immutability).
1. **Slice 1**: Auth + users/roles/org (V1), login UI, app shell.
2. **Slice 2**: Projects + members (V2) with resource-level authz + UI.
3. **Slice 3**: Business partners (V3) + UI.
4. **Slice 4**: Contract creation/draft/items (V4) + UI.
5. Approval engine (V5) + contract submit/approve.
6. Documents (V6).
7. Change orders (V7), contract current-value calc.
8. Payments (V8) with limit/retention rules.
9. Final settlement (V9).
10. Audit & reporting (V10), dashboards, Playwright e2e, hardening.

Each slice: backend + frontend + migration + tests, build run, honest verification report.
