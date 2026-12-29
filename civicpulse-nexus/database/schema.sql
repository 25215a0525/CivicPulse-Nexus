CREATE TABLE IF NOT EXISTS departments (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    officer_name VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS citizens (
    citizen_id VARCHAR(32) PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    date_of_birth DATE,
    gender VARCHAR(30),
    phone_number VARCHAR(20) NOT NULL,
    email VARCHAR(160) NOT NULL,
    address VARCHAR(400) NOT NULL,
    ward_number INTEGER NOT NULL,
    sample BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS services (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    category VARCHAR(60) NOT NULL,
    description VARCHAR(500) NOT NULL,
    turnaround VARCHAR(60) NOT NULL,
    icon VARCHAR(30) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS municipal_applications (
    id VARCHAR(32) PRIMARY KEY,
    citizen_id VARCHAR(32) NOT NULL REFERENCES citizens(citizen_id),
    service_id BIGINT NOT NULL REFERENCES services(id),
    department_id BIGINT REFERENCES departments(id),
    status VARCHAR(30) NOT NULL,
    workflow_stage VARCHAR(30) NOT NULL,
    description VARCHAR(2000),
    applicant_name VARCHAR(200),
    mobile VARCHAR(20),
    email VARCHAR(160),
    address VARCHAR(400),
    ward INTEGER,
    application_date DATE,
    child_name VARCHAR(200),
    child_date_of_birth DATE,
    business_name VARCHAR(100),
    permit_type VARCHAR(100),
    remarks VARCHAR(2000),
    sample BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_application_status ON municipal_applications(status);
CREATE INDEX IF NOT EXISTS idx_application_citizen ON municipal_applications(citizen_id);

CREATE TABLE IF NOT EXISTS application_documents (
    id BIGSERIAL PRIMARY KEY,
    application_id VARCHAR(32) NOT NULL REFERENCES municipal_applications(id) ON DELETE CASCADE,
    document_type VARCHAR(100) NOT NULL,
    file_name VARCHAR(500),
    content_type VARCHAR(80),
    file_size BIGINT,
    status VARCHAR(30),
    rejection_reason VARCHAR(2000),
    uploaded_at TIMESTAMP,
    verified_at TIMESTAMP
);

CREATE TABLE IF NOT EXISTS workflow_history (
    id BIGSERIAL PRIMARY KEY,
    application_id VARCHAR(32) NOT NULL REFERENCES municipal_applications(id) ON DELETE CASCADE,
    stage VARCHAR(100) NOT NULL,
    action VARCHAR(30) NOT NULL,
    remarks VARCHAR(2000),
    acted_by VARCHAR(100),
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS certificates (
    id BIGSERIAL PRIMARY KEY,
    application_id VARCHAR(32) NOT NULL UNIQUE REFERENCES municipal_applications(id),
    certificate_number VARCHAR(32) NOT NULL UNIQUE,
    certificate_type VARCHAR(30) NOT NULL,
    certificate_fee NUMERIC(19,2),
    issue_date DATE,
    issuing_authority VARCHAR(100),
    digital_signature VARCHAR(500),
    verification_code VARCHAR(500),
    created_at TIMESTAMP NOT NULL
);
