# Runtime Validation Report

**Generated**: 2026-12-28
**Target**: `C:\Users\nikitha\Downloads\demo\demo\civicpulse-nexus`

## Summary

| Step | Status | Exit Code | Details |
|---|---|---:|---|
| Main backend tests | PASS | 0 | 21 passed; no failures, errors, or skips |
| Reporting-service tests | PASS | 0 | 4 passed; no failures, errors, or skips |
| Frontend production build | PASS | 0 | `npm run build` succeeded; Vite reports a large chunk and Lucide module-directive warnings |
| Main backend startup | FAIL | 1 | Java debugger launch reported Maven build exit 1 and provided no actionable build output; no active session or listener on 8080 |
| Reporting-service startup | UNVERIFIED | N/A | Not launched because database credentials were unavailable to the tool process; no listener on 8087 |
| Browser E2E | PARTIAL | N/A | Browser opened the app and observed its redirect to the Keycloak sign-in page; authenticated dashboard journeys were not run |

**Overall**: NEEDS_SIGNOFF — code tests/build pass, but authenticated, database-backed application operation remains unverified.

## Changes made during finalization

- Added local Keycloak JWK/issuer defaults to the main backend and reporting service, matching the existing frontend configuration (`http://localhost:8180`, realm `civicpulse`). Environment variables still override these defaults; issuer validation remains enabled.
- Added a daily six-metric snapshot to the dashboard and connected it to `GET /api/reports/today`.
- No dependencies were upgraded and no database migration was run.

## Environment and service availability

- **PostgreSQL**: Windows PostgreSQL service is running; port 5432 accepts connections. A non-interactive login attempt failed because the tool process had no password. DB_USERNAME/DB_PASSWORD were not visible in process, user, or machine environment scopes.
- **Kafka**: `civicpulse-kafka` container is running on port 9092. All six source topics (`grievance-filed`, `grievance-escalated`, `grievance-resolved`, `certificate-issued`, `application-submitted`, `welfare-disbursed`) were described successfully with one partition and a leader each. Their retry and DLT topics are present. Live publishing, consumption, and database persistence were not verified.
- **Keycloak**: `civicpulse-keycloak` is running on port 8180. Realm discovery and JWKS returned HTTP 200; JWKS contained two keys. Browser navigation reached the Keycloak sign-in page. No credentials were entered, and successful authentication was not verified.
- **Frontend**: Vite is listening on port 5173 and returned HTTP 200. It redirects unauthenticated users to Keycloak. The dashboard behind authentication was not inspected.
- **Main backend / reporting service**: ports 8080 and 8087 are not listening.
- **Database migration status**: `milestone4-events.sql` and `milestone4-reporting.sql` were not applied. The reporting schema/table state and stored event rows remain unverified.

## Reporting API results

The backend tests passed, including reporting API/security/validation tests in the reporting-service H2 test profile. The following live endpoints were **not** verified because the reporting service was not running:

| Method and path | Live result |
|---|---|
| `GET /api/reports/summary` | UNVERIFIED |
| `GET /api/reports/departments` | UNVERIFIED |
| `GET /api/reports/trend?days=7` | UNVERIFIED |
| `GET /api/reports/today` | UNVERIFIED |
| `POST /api/reports/feedback` | UNVERIFIED |
| `GET /api/reports/export` | UNVERIFIED |

## Test evidence and limitations

- Main backend: 21 passed, 0 failed, 0 errors, 0 skipped (`mvnw.cmd ... backend\pom.xml clean test`).
- Reporting service: 4 passed, 0 failed, 0 errors, 0 skipped (`mvnw.cmd ... reporting-service\pom.xml clean test`).
- Frontend production build: passed after adding the daily report panel.
- `git diff --check`: passed; Git emitted a README line-ending notice only.
- Main application debug launch returned Maven exit code 1, but the debug tool did not provide the underlying Maven output. The wrapper test build succeeds; the exact cause of the debugger tool's build failure is therefore unresolved. No automatic retry or shell-based bypass was performed.
- Reporting-service tests use isolated H2 and test JWTs; they do not prove live PostgreSQL connectivity, Keycloak token validation against the running realm, live Kafka delivery, or event persistence.
- Kafka retry/DLT topics exist, but no real event was published for this validation. Duplicate handling was verified only in automated tests.
- Browser access confirmed the Keycloak redirect only. The authenticated dashboard, refresh, daily metrics, feedback submission, CSV download, and six live KPI values remain unverified.

## Remaining steps

1. Make `DB_USERNAME=civicpulse` and `DB_PASSWORD` available to the VS Code/tool process through a secure local environment mechanism. Do not send the password in chat.
2. Verify a read-only connection to `civicpulse_db` and inspect existing tables/counts.
3. Apply the two additive migrations using the documented `psql -v ON_ERROR_STOP=1` procedure, then verify table/column presence and existing row preservation.
4. Diagnose the debugger launch's Maven exit using its detailed output; after database configuration is available, start both Spring services and verify health/ports.
5. Verify the six secured reporting endpoints, real Kafka event publishing/consumption/deduplication, and persistence.
6. Sign in through Keycloak and verify the authenticated dashboard, daily snapshot, auto-refresh, feedback, and CSV export. Install/configure Chromium only if the existing browser tooling cannot run the required flows.
