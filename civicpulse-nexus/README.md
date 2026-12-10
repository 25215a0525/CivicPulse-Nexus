# CivicPulse Nexus

Milestone 1 of the Smart Governance Platform: citizen records, municipal services, grievances, complaint tracking, escalation, and SLA monitoring.

## Requirements

- Node.js 20.19+ (or 22.12+) and npm
- Java 17+
- Maven 3.9+
- PostgreSQL 14+

## 1. Create the PostgreSQL database

Start PostgreSQL, then create the database using `psql` or pgAdmin:

```sql
CREATE DATABASE civicpulse_db;
```

The backend creates and updates the seven application tables with Hibernate. Set the database password through an environment variable; credentials are not stored in the project.

PowerShell:

```powershell
$env:DB_USERNAME = "postgres"
$env:DB_PASSWORD = "your-local-postgres-password"
```

Optional connection overrides are `DB_HOST`, `DB_PORT`, `DB_NAME`, and `SERVER_PORT`.

## 2. Run the Spring Boot API

In a terminal:

```powershell
cd backend
mvn spring-boot:run
```

The API listens on `http://localhost:8080`. On first startup, it creates the service and department reference records plus the clearly marked Ramesh Kumar demonstration citizen and grievance. Its June 15, 2026 SLA deadline is historical; it is displayed as overdue but is **not** automatically escalated.

## 3. Run the React frontend

Open a second terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). To point to another API host, set `VITE_API_URL` to the API base URL, for example `http://localhost:8080/api`.

If the backend is unavailable, the UI shows clearly identified demo records and an offline banner. Edits made in offline demo mode are held in memory only and are not represented as database-persisted changes. Start the API and use **Retry connection** to load the persisted records.

## Included modules

- Dashboard with the requested KPI benchmarks, activity visualization, and priority grievance
- Citizen directory with registration, search, ward filtering, editing, and confirmed deletion
- Citizen services and application tracking
- Grievance registration, assignment, search, filters, editing, resolution, and confirmed deletion
- Complaint workflow timeline and grievance history
- Manual escalation with reason, responsible officer, and escalation history
- SLA monitoring computed from grievance records

No Budget or Reports milestone workflows are included. Budget and Reports are outside this scope.

## REST endpoints

- `GET|POST /api/citizens`, `GET|PUT|DELETE /api/citizens/{id}`
- `GET /api/services`, `GET|POST /api/services/applications`, `PUT /api/services/applications/{id}`
- `GET|POST /api/grievances`, `GET|PUT|DELETE /api/grievances/{id}`
- `GET /api/grievances/{id}/history`, `POST /api/grievances/{id}/escalate`
- `GET /api/escalations`
- `GET /api/sla/summary`, `GET /api/sla/overdue`, `GET /api/sla/performance`

## Verification

```powershell
cd frontend
npm run build

cd ..\backend
mvn test
```

## Milestone 2

The application also includes municipal permit, certificate, license, approval, document verification and dashboard flows. The seed data includes:

- Priya Sharma, applicant `Priya Sharma`, application `APP-2024-1247`
- Aarav, born `15-May-2026`
- Approved birth certificate `BC-2024-1247`, issued `15-Jun-2026`
- Verified Aadhaar and Hospital Record demonstration documents
- Demonstration permit and trade-license records
- 10 additional citizen applications across certificate, permit and license workflows

Certificate PDFs are generated as real PDF attachments with applicant details, certificate ID, issuing authority, digital signature text and verification code.
