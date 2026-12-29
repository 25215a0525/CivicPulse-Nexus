# CivicPulse Nexus

Smart Governance Platform for citizen services, grievances, welfare programs, fund disbursement, budgets, expense tracking, and utilization monitoring. Milestone 3 is implemented as separate packages in the existing Spring Boot monolith; it does not create additional services or databases.

## Requirements

- Node.js 20.19+ (or 22.12+) and npm
- Java 25 (the version declared in `backend/pom.xml`)
- Maven 3.9+, or the repository-level Maven Wrapper (`..\..\mvnw.cmd` when run from `backend`)
- PostgreSQL 14+
- Kafka 3.x when event-driven disbursement-to-budget recording is enabled
- A configured Keycloak realm for authenticated application use

## 1. Create the PostgreSQL database

Start PostgreSQL, then create the database using `psql` or pgAdmin:

```sql
CREATE DATABASE civicpulse_db;
```

The backend uses PostgreSQL and Hibernate `ddl-auto=update`; it does not drop existing tables. The H2 `create-drop` setting is restricted to tests. For the additive Milestone 3 constraints and indexes (including the non-failed-payment partial unique index), apply the safe, repeatable SQL script once before using the welfare APIs:

```powershell
psql -v ON_ERROR_STOP=1 -d civicpulse_db -f database/milestone3.sql
```

The script adds tables/indexes only and preserves existing citizen, application, and grievance records. Set database credentials through environment variables; never commit them.

PowerShell:

```powershell
$env:DB_USERNAME = "civicpulse"
$env:DB_PASSWORD = "your-local-postgres-password"
$env:KEYCLOAK_JWK_SET_URI = "https://your-keycloak/realms/civicpulse/protocol/openid-connect/certs"
$env:KEYCLOAK_ISSUER_URI = "https://your-keycloak/realms/civicpulse"
$env:CERTIFICATE_KEYSTORE_PATH = "C:\secure\civicpulse-signing.p12"
$env:CERTIFICATE_KEYSTORE_PASSWORD = "use-a-secret-manager-or-local-secret"
```

Optional connection overrides are `DB_HOST`, `DB_PORT`, `DB_NAME`, and `SERVER_PORT`. Keep the PKCS12 keystore outside the repository and restrict its filesystem access. Keycloak realm roles are mapped to `ROLE_ADMIN`, `ROLE_OFFICER`, `ROLE_COMMISSIONER`, and `ROLE_CITIZEN`.

## 2. Run the Spring Boot API

In a terminal:

```powershell
cd backend
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. On first startup, it creates the service and department reference records plus the clearly marked Ramesh Kumar demonstration citizen and grievance. Its June 15, 2026 SLA deadline is historical; it is displayed as overdue but is **not** automatically escalated.

Run the backend from `backend` with `..\..\mvnw.cmd -f pom.xml spring-boot:run` (or replace `spring-boot:run` with `test`). The Maven Wrapper is at the repository root.

## 3. Run the React frontend

Open a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). Set `VITE_API_URL` to the API base URL (normally `http://localhost:8080/api`) and configure `VITE_KEYCLOAK_URL`, `VITE_KEYCLOAK_REALM`, and `VITE_KEYCLOAK_CLIENT_ID` in `frontend/.env.local`.

Welfare and budget screens use backend data only. They show explicit API errors and do not substitute local demo values when a welfare request fails.

## Included modules

- Dashboard with live reporting KPIs, grievance trends, department performance, feedback, and export
- Citizen directory with registration, search, ward filtering, editing, and confirmed deletion
- Citizen services and application tracking
- Grievance registration, assignment, search, filters, editing, resolution, and confirmed deletion
- Complaint workflow timeline and grievance history
- Manual escalation with reason, responsible officer, and escalation history
- SLA monitoring computed from grievance records
- Milestone 2 certificate, permit, license, document, and approval workflows
- Milestone 3 scheme, eligibility, beneficiary, disbursement, budget, expense, and utilization workflows

## Milestone 4 — Reporting and event integration

The backend remains a Spring Boot monolith. `backend/reporting-service` is a separate Maven application, not a parent-module conversion. It uses the existing `civicpulse_db` with environment-based configuration and creates only its reporting tables using Hibernate's additive `update` mode. Set `DB_PASSWORD` in the process environment and explicitly set `DB_USERNAME=civicpulse` for both applications. The existing monolith otherwise defaults to `postgres` when `DB_USERNAME` is unset.

Apply the additive event/certificate/reporting migration if managing schema through SQL:

```powershell
psql -v ON_ERROR_STOP=1 -d civicpulse_db -f database/milestone4-events.sql
psql -v ON_ERROR_STOP=1 -d civicpulse_db -f database/milestone4-reporting.sql
```

Run the reporting-service tests or start it from its directory with the repository wrapper:

```powershell
cd backend\reporting-service
..\..\..\mvnw.cmd -f pom.xml test
..\..\..\mvnw.cmd -f pom.xml spring-boot:run
```

It listens on port `8087`. The service requires `KEYCLOAK_JWK_SET_URI` and validates JWTs using the same issuer/audience environment settings as the backend. Set `REPORTING_KAFKA_TOPICS_ENABLED=true` when the existing Kafka broker is running to create the six reporting topics: `grievance-filed`, `grievance-escalated`, `grievance-resolved`, `certificate-issued`, `application-submitted`, and `welfare-disbursed`.

The backend stores grievance filing, escalation, resolution, application submission, certificate issuance and paid welfare disbursement events in the additive `domain_event_outbox` table in the same transaction as the business change. Welfare also retains its existing `welfare.disbursement.paid` topic for budget expense processing; reporting consumes the `welfare-disbursed` event published alongside it. The reporting consumer persists unique topic/message-key pairs so Kafka redelivery cannot double-count metrics.

Reporting calculations use the persisted events and citizen feedback records. The API exposes:

- `GET /api/reports/summary` — all six KPIs: citizen satisfaction, service SLA, certificate revenue, welfare disbursements, grievance resolution rate, and MTTR.
- `GET /api/reports/departments` — filed/resolved and SLA/MTTR figures by department.
- `GET /api/reports/trend?days=7` — daily grievance counts.
- `GET /api/reports/today` — today's KPI values.
- `POST /api/reports/feedback` — validated 1–5 star citizen feedback.
- `GET /api/reports/export` — department CSV download.

All reporting endpoints require a valid Keycloak JWT. The existing frontend dashboard uses `VITE_REPORTING_API_URL` (default `http://localhost:8087/api`), displays live API values without sample substitutions, and refreshes the report data every 10 seconds.

## REST endpoints

- `GET|POST /api/citizens`, `GET|PUT|DELETE /api/citizens/{id}`
- `GET /api/services`, `GET|POST /api/services/applications`, `PUT /api/services/applications/{id}`
- Application management: `GET|POST /api/applications`, `GET|PUT|DELETE /api/applications/{id}`, `GET /api/applications/{id}/workflow`, `GET /api/applications/{id}/approval-history`
- Issued certificates: `GET /api/certificates`, `POST /api/certificates/generate/{applicationId}`, `GET /api/certificates/verify/{certificateNumber}`, `GET /api/certificates/download/{id}`
- `GET|POST /api/grievances`, `GET|PUT|DELETE /api/grievances/{id}`
- `GET /api/grievances/{id}/history`, `POST /api/grievances/{id}/escalate`
- `GET /api/escalations`
- `GET /api/sla/summary`, `GET /api/sla/overdue`, `GET /api/sla/performance`
- Scheme management: `POST|GET /api/welfare/schemes`, `GET /api/welfare/schemes/{id}`, `PUT /api/welfare/schemes/{id}/activate`, `PUT /api/welfare/schemes/{id}/close`, `GET /api/welfare/schemes/{id}/summary`
- Eligibility/enrollment: `POST /api/welfare/schemes/{id}/eligibility`, `POST /api/welfare/schemes/{id}/enroll`
- Beneficiaries: `GET /api/welfare/beneficiaries?schemeId=&status=&q=&page=&size=`, `PUT /api/welfare/beneficiaries/{id}/status`, `GET /api/welfare/beneficiaries/{id}/history`
- Payments: `POST /api/welfare/disbursements/compliance`, `POST /api/welfare/disbursements`, `GET /api/welfare/disbursements`, `PUT /api/welfare/disbursements/{id}/approve`, `PUT /api/welfare/disbursements/{id}/fail`
- Budgets: `POST|GET /api/budgets`, `GET /api/budgets/report?fiscalYear=2026-27`
- Expenses: `POST /api/budgets/{id}/expenses`, `GET /api/budgets/{id}/expenses`, `GET /api/budgets/{id}/categories`

## Milestone 3 workflow and data

The Milestone 3 data lives in `com.civicpulse.welfare`:

- `WelfareScheme` persists dates, eligibility limits, benefit and allocation amounts, status, and allowed wards in a PostgreSQL-compatible collection table.
- Eligibility is a non-persistent dry run. Enrollment persists APPLIED-to-ELIGIBLE or APPLIED-to-REJECTED history and all rejection reasons.
- Beneficiary transitions are limited to ELIGIBLE→ACTIVE, ACTIVE→SUSPENDED, and SUSPENDED→ACTIVE.
- Disbursement creation locks the scheme allocation and reserves its benefit amount as PENDING. PAID and PENDING amounts count against the scheme; FAILED payments do not.
- The six payment checks are beneficiary active, scheme active, scheme dates, non-future payment period, no existing PENDING/PAID payment for the same beneficiary-period, and sufficient remaining allocation.
- Approval is Commissioner-only and enforces four-eyes review. Payment amount is taken from the scheme, not from the request.
- Indian fiscal years use April-to-March (for example, November 2026 is 2026-27). Budgets use `NUMERIC` values, optimistic versioning, and row locks for expense recording.
- Expense utilization is HEALTHY below 80%, WATCH from 80% to below 95%, and CRITICAL at 95% or above. Zero allocations safely report 0%.
- Audit rows are immutable from application code. Expense `source_ref` is unique; repeated Kafka delivery is idempotent.

### Entity fields

| Entity / table | Persisted fields |
|---|---|
| `WelfareScheme` / `welfare_scheme` | `id`, unique `code`, `name`, `department`, `description`, `allocatedBudget`, `benefitAmount`, `minAge`, `maxAge`, `maxAnnualIncome`, `status`, `startDate`, `endDate`, `createdAt`; `allowedWards` are stored in `welfare_scheme_allowed_wards` |
| `Beneficiary` / `beneficiary` | `id`, `scheme`, `citizen`, `citizenName`, `declaredIncome`, `status`, `rejectionReason`, `enrolledAt`; a scheme/citizen pair is unique |
| `BeneficiaryStatusHistory` / `beneficiary_status_history` | `id`, `beneficiary`, `previousStatus`, `newStatus`, `actor`, `details`, `createdAt` |
| `Disbursement` / `disbursement` | `id`, `beneficiary`, `scheme`, `amount`, `paymentPeriod`, `status`, unique `reference`, `createdBy`, `approvedBy`, `createdAt`, `paidAt`, `failureReason` |
| `DepartmentBudget` / `department_budget` | `id`, normalized `department`, `fiscalYear`, `allocatedAmount`, `spentAmount`, optimistic-lock `version`, `createdAt`; department/year is unique |
| `Expense` / `expense` | `id`, `budget`, `category`, `amount`, `description`, `sourceType`, unique `sourceRef`, `createdAt` |
| `AuditLog` / `audit_log` | `id`, `actor`, `action`, `entity`, `entityId`, `details`, `createdAt`; mapped immutable in the application |
| `DisbursementOutbox` / `disbursement_outbox` | `id`, unique `disbursementId`, `messageKey`, `payload`, `attempts`, `lastError`, `nextAttemptAt`, `publishedAt`, `createdAt` |

Statuses are stored as strings: schemes use `DRAFT`, `ACTIVE`, `CLOSED`; beneficiaries use `ELIGIBLE`, `ACTIVE`, `SUSPENDED`, `REJECTED`; disbursements use `PENDING`, `PAID`, `FAILED`. Monetary values are PostgreSQL `NUMERIC(19,2)` and handled as Java `BigDecimal`.

### Kafka event flow

Commissioner approval stores the payment and a `disbursement_outbox` record in the same database transaction. A scheduled publisher sends committed outbox records to `welfare.disbursement.paid`, keyed by department. The consumer records `WELFARE_PAYOUT` expenses; duplicate delivery is safe. Consumer processing has three retries at two-second intervals, then logs the dead-letter event. Configure Kafka to enable this flow:

```powershell
$env:WELFARE_KAFKA_ENABLED = "true"
$env:KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
$env:KAFKA_CONSUMER_GROUP = "civicpulse-budget"
```

When Kafka is disabled (the default), successful approvals remain durably queued in the outbox; automatic budget expense recording waits until Kafka is enabled. In production, set topic replication to match the cluster (the local default of one replica is for single-broker development only).

### Authorization

All `/api/**` endpoints require a valid Keycloak JWT except the existing public certificate-verification route. Welfare permissions:

| Operation | Roles |
|---|---|
| Create, activate, or close schemes | ADMIN |
| Eligibility, enrollment, beneficiary listing/status | ADMIN, OFFICER |
| Payment compliance/listing | ADMIN, OFFICER, COMMISSIONER |
| Create or fail a payment | ADMIN, OFFICER |
| Approve a payment | COMMISSIONER only |
| Create budgets or manual expenses | ADMIN, COMMISSIONER |
| Read budgets, expenses, categories, reports | ADMIN, OFFICER, COMMISSIONER |

Unauthenticated requests receive 401; authenticated users without the required role receive 403. The browser only hides disallowed actions; backend method security is authoritative.

### Example requests

Create a scheme (ADMIN):

```json
{
  "code": "SENIOR-2026",
  "name": "Senior Support",
  "department": "Welfare",
  "description": "Monthly assistance",
  "allocatedBudget": 500000,
  "benefitAmount": 2500,
  "minAge": 60,
  "maxAge": 120,
  "maxAnnualIncome": 300000,
  "allowedWards": [1, 2, 3],
  "startDate": "2026-04-01",
  "endDate": "2027-03-31"
}
```

Check or create a payment:

```json
{"beneficiaryId": 15, "paymentPeriod": "2026-12"}
```

The compliance response includes `compliant`, every `violations` entry, server-calculated `amount`, and `remainingAllocation`. A payment request does not accept a client-controlled amount.

Example successful compliance response:

```json
{
  "compliant": true,
  "violations": [],
  "beneficiaryId": 15,
  "schemeId": 1,
  "paymentPeriod": "2026-12",
  "amount": 2500.00,
  "remainingAllocation": 500000.00
}
```

## Verification

```powershell
cd frontend
npm run build

cd ..\backend
..\..\mvnw.cmd -f pom.xml test
```

Backend tests use an isolated H2 database and test security users; they do not prove connectivity to a live PostgreSQL, Keycloak, or Kafka instance. The production database is never reset by the test command.

## Milestone 2

The application also includes municipal permit, certificate, license, approval, document verification, and dashboard flows. The seed data includes:

- Priya Sharma, applicant `Priya Sharma`, application `APP-2024-1247`
- Aarav, born `15-May-2026`
- Approved birth certificate `BC-2024-1247`, issued `15-Jun-2026`
- Verified Aadhaar and Hospital Record demonstration documents
- Demonstration permit and trade-license records
- 10 additional citizen applications across certificate, permit and license workflows

Certificate PDFs are generated as PDF attachments. Certificate signatures use RSA and a persistent PKCS12 key; configure the protected keystore variables before production use.

## Known setup and verification limits

- The database migration is additive and must be applied to the intended PostgreSQL database before relying on its partial unique payment index. Never run it against an unverified connection.
- Keycloak issuer/JWKS URLs and credentials are installation-specific and are not supplied by this repository.
- A Kafka broker and a valid department budget for the payment fiscal year are required for automatic disbursement expense recording. Confirm the outbox is draining after deployment.
- Live PostgreSQL, Keycloak login/JWT signature validation, and Kafka broker delivery require those external services; the automated test suite uses H2 and test principals.
- The current Maven backend folder does not contain a Maven Wrapper script.
