# CivicPulse Nexus — Milestone 4 Final Status

**Checked:** 2026-12-29
**Workspace:** `C:\Users\nikitha\Downloads\demo\demo\civicpulse-nexus`

## Executive status

**PARTIALLY VERIFIED — live database-backed operation is blocked by local configuration.**

The existing application contains Milestones 1–4 implementation, and the backend test suites and frontend production build pass. The frontend, PostgreSQL service, Kafka broker, and Keycloak are reachable. The main backend and reporting service are not running. This session cannot see database credentials or the certificate keystore configuration, so I did not connect to the database, apply migrations, or claim live API/event persistence success.

## Requirements audit

| Area | Source/test evidence | Current status |
|---|---|---|
| Milestone 1 — citizen CRUD, validation and duplicate handling | Citizen controller/service, DTO validation, and backend API tests exist. | **Implemented in source; H2 tests pass.** Live PostgreSQL data and complete role flows unverified. |
| Milestone 1 — grievances, workflow history, routing, SLA and escalation | Grievance service has transitions, history, routing, overdue scheduling and escalation caps; backend tests pass. | **Implemented in source; H2 tests pass.** Scheduled processing and persistence against PostgreSQL unverified. |
| Milestone 2 — applications, approvals and workflow history | Application, approval, permit and license services/controllers exist. | **Implemented in source.** Live end-to-end citizen/officer/commissioner flow unverified. |
| Milestone 2 — documents and certificates | Document service stores bytes, checks 5 MB/type/signature, hashes SHA-256, records status history; certificates use OpenPDF and `SHA256withRSA`. | **Implemented in source.** Live document/database and certificate download/verification unverified. |
| Milestone 2 — persistent signing key | PKCS12 provider reopens a stored key. Added fail-closed behavior if an existing keystore lacks the configured alias, plus a regression test. | **Provider tests pass.** No keystore path/password is configured in this session; production startup and real certificate signing cannot be verified. |
| Milestone 3 — welfare and budgets | Welfare/budget services and role guards exist; automated API tests pass, including payment approval rules. | **Implemented in source; H2 tests pass.** Real PostgreSQL state, Kafka welfare outbox, and live role enforcement unverified. |
| Milestone 4 — event outbox and six consumers | Outbox publishers and reporting consumer/processor exist for all six reporting topics. Duplicate-key handling, retry/DLT configuration, and processing tests exist. | **Implemented in source; automated tests pass.** No live event was published or confirmed persisted in PostgreSQL. |
| Milestone 4 — KPIs | Reporting service derives satisfaction, SLA, certificate revenue, paid welfare, resolution rate and MTTR from saved feedback and persisted reporting events. Empty denominators return zero. | **Implemented and tested using isolated H2.** Actual database event coverage and displayed values unverified. |
| Milestone 4 — APIs and dashboard | Six reporting API mappings exist. Dashboard calls summary, departments, 7-day trend and today, refreshes every 10 seconds, and has feedback/export/loading/error/empty states. | **Source and production build pass.** No live API response or authenticated dashboard was verified. |
| Authentication and authorization | Main API maps Keycloak realm roles and has method-level role checks; reporting endpoints require JWT authentication. | **Keycloak discovery/JWKS reachable.** Successful login, token validation and role-specific requests were not tested. |
| No fabricated reporting data on failure | Dashboard clears report values on request failure and displays an error. App bootstrap clears backend collections instead of filling them with sample records. | **Verified by source inspection.** Static demo constants remain declared but are not used as a fallback. |

## Database verification and migration status

### Live database

- PostgreSQL 18 Windows service is running; `pg_isready` accepted connections on port 5432.
- A non-interactive `psql` connection could not authenticate: the tool process reported `fe_sendauth: no password supplied`.
- `DB_USERNAME`, `DB_PASSWORD`, `PGPASSFILE`, and the relevant credential variables were not present in the process environment; no `%APPDATA%\postgresql\pgpass.conf` was found.
- **Live tables, columns, PKs, FKs, indexes, row counts, `reporting_events`, `domain_event_outbox`, `feedback`, and the KPI-related tables were not queried. Their live presence is unknown.**

### Backup inspection

`C:\Users\nikitha\Desktop\civicpulse_before_milestone4.backup` exists. It is an 82,394-byte PostgreSQL custom-format backup for `civicpulse_db`, created 2026-12-28, with 208 TOC entries and 28 table-data entries (PostgreSQL 18.7). Its TOC includes `certificates`; it does not include `reporting_events`, `domain_event_outbox`, `feedback`, `dashboard_metrics`, or `department_stats`. This is a pre-Milestone-4 backup, **not evidence of the current live schema**. It was inspected only; it was not restored or modified.

### Migration review

- `database/milestone4-events.sql`: adds `certificates.certificate_fee`, `domain_event_outbox`, and its pending-event index.
- `database/milestone4-reporting.sql`: adds `reporting_events` and its type/time index; conditionally casts an existing `feedback.citizen_id` UUID to text.
- The scripts were inspected but **not applied**. The conditional feedback column conversion can affect an existing schema and must only be run after examining the actual column and taking an approved backup. No database records were changed.
- Reporting `Feedback.citizen_id` was constrained in JPA to 120 characters to match its request validation and the reporting migration’s target length.
- `dashboard_metrics` and `department_stats` are mapped entities, but the reporting KPI service currently calculates from `reporting_events` and `feedback`; their runtime use/table state was not verified.

## Kafka, identity and ports

| Component | Result |
|---|---|
| PostgreSQL | Port 5432 listening; authenticated DB query blocked |
| Kafka | Port 9092 listening; all six reporting source topics present |
| Keycloak | Port 8180 listening; realm discovery HTTP 200, issuer matches configured local realm, JWKS HTTP 200 (2 keys) |
| Main backend | Port 8080 **not listening** |
| Reporting service | Port 8087 **not listening** |
| Frontend | Port 5173 listening; root HTTP 200 |

Kafka topic presence is not proof of message processing. Retry and DLT behavior and idempotence were exercised only by source/tests, not against the running broker in this session. No reporting API endpoint received a live request because the reporting service was not running.

## Startup diagnosis

The Java debugger launch was attempted for both Spring Boot applications. Each returned a generic **Maven build exit code 1** without the underlying Maven/goal output. The debug tool exposed no active session or usable terminal log. Wrapper `clean test` builds succeed, so the exact debugger-reported `MojoExecutionException`/`MojoFailureException` root cause **cannot be confirmed from available logs**; do not treat it as diagnosed.

Separate confirmed startup blockers in the current tool environment:

1. The applications cannot authenticate to PostgreSQL without `DB_USERNAME` and `DB_PASSWORD`.
2. The main backend’s signing provider intentionally fails fast without `CERTIFICATE_KEYSTORE_PATH` and `CERTIFICATE_KEYSTORE_PASSWORD`; neither is set in this session.
3. There is no existing keystore path configured here. Do not generate a replacement signing key until the operator confirms whether an existing production key/keystore must be preserved.

The JWK/issuer values now default to the running local Keycloak realm, with environment overrides retained. The successful discovery/JWKS probes verify endpoint availability, not application JWT acceptance.

## Tests and verification run

- Main backend `clean test`: **22 passed, 0 failed, 0 errors, 0 skipped**. Includes API tests, role converter, event outbox tests, welfare tests and PKCS12 persistence/alias tests.
- Reporting service `clean test`: **4 passed, 0 failed, 0 errors, 0 skipped**. Uses isolated H2; includes event processing/deduplication and reporting API/security/validation tests.
- Frontend `npm run build`: **passed**. Existing Vite chunk-size and Lucide module-directive warnings remain.
- Frontend HTTP probe: **200** on port 5173.
- Keycloak discovery and JWKS probes: **200**.
- Kafka reporting-topic check: **6/6 present**.
- `git diff --check`: **passed** (Git emitted a README LF/CRLF notice).
- Database migration, live schema comparison, live API calls, live Kafka delivery/persistence, authenticated browser flows and data persistence across service restarts: **not run / unverified**.

## Files changed in this audit pass

- `backend/src/main/java/com/civicpulse/service/PersistentCertificateSigningKeyProvider.java` — refuse to create a replacement key when an existing keystore lacks the configured alias.
- `backend/src/test/java/com/civicpulse/PersistentCertificateSigningKeyProviderTest.java` — regression test verifies the existing key is retained when a wrong alias is configured.
- `backend/reporting-service/src/main/java/com/civicpulse/reporting/entity/Feedback.java` — JPA citizen ID length now matches the API/migration limit.
- `MILESTONE4_FINAL_STATUS.md` — this evidence-based status report.

Earlier uncommitted Milestone 1–4 work was already present in the worktree and was preserved; no files were deleted, no database was restored/reset, and dependencies were not upgraded.

## Required local steps to finish live verification

1. Start a **new VS Code process** with process-scoped `DB_USERNAME=civicpulse` and `DB_PASSWORD`, so the tools inherit them. Do not put the password in source control or chat. A process-only PowerShell method is:

   ```powershell
   $env:DB_USERNAME = 'civicpulse'
   $secure = Read-Host 'PostgreSQL password' -AsSecureString
   $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
   try {
       $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
   } finally {
       [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
   }
   code 'C:\Users\nikitha\Downloads\demo\demo\civicpulse-nexus'
   ```

   Close existing VS Code windows first; otherwise `code` may forward to an old process that does not inherit the new environment.

2. Set `CERTIFICATE_KEYSTORE_PATH`, `CERTIFICATE_KEYSTORE_PASSWORD`, and (if needed) `CERTIFICATE_KEY_ALIAS` to the **existing protected signing keystore** and its alias. Keep the keystore outside the repository. Do not replace it if prior certificates depend on it.
3. Re-run a read-only PostgreSQL schema inventory and compare the actual tables/columns/constraints with the entities and scripts. Confirm the pre-M4 backup is safely retained.
4. Only after inspecting current state, apply the missing safe migration(s) via the documented `psql -v ON_ERROR_STOP=1` procedure, then query the schema again. Obtain approval first if the actual schema requires any non-additive or data-transforming change.
5. Start both Spring services with the configured environment, verify authenticated APIs and roles, publish a safe test event, and confirm one persisted event plus duplicate suppression. Then verify the authenticated dashboard, refresh, feedback and CSV flow.
