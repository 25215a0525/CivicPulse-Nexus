-- Additive, rerunnable PostgreSQL migration for CivicPulse Milestone 3.
-- It never modifies or removes existing citizen, application, or grievance data.

CREATE TABLE IF NOT EXISTS welfare_scheme (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    department VARCHAR(120) NOT NULL,
    description VARCHAR(2000),
    allocated_budget NUMERIC(19,2) NOT NULL CHECK (allocated_budget > 0),
    benefit_amount NUMERIC(19,2) NOT NULL CHECK (benefit_amount > 0),
    min_age INTEGER NOT NULL CHECK (min_age >= 0),
    max_age INTEGER NOT NULL CHECK (max_age >= min_age),
    max_annual_income NUMERIC(19,2) NOT NULL CHECK (max_annual_income >= 0),
    status VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL CHECK (end_date >= start_date),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS welfare_scheme_allowed_wards (
    scheme_id BIGINT NOT NULL REFERENCES welfare_scheme(id),
    ward_number INTEGER NOT NULL CHECK (ward_number > 0),
    ward_order INTEGER NOT NULL,
    PRIMARY KEY (scheme_id, ward_order),
    UNIQUE (scheme_id, ward_number)
);

CREATE TABLE IF NOT EXISTS beneficiary (
    id BIGSERIAL PRIMARY KEY,
    scheme_id BIGINT NOT NULL REFERENCES welfare_scheme(id),
    citizen_id VARCHAR(32) NOT NULL REFERENCES citizens(citizen_id),
    citizen_name VARCHAR(120) NOT NULL,
    declared_income NUMERIC(19,2) NOT NULL CHECK (declared_income >= 0),
    status VARCHAR(20) NOT NULL,
    rejection_reason VARCHAR(2000),
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_beneficiary_scheme_citizen UNIQUE (scheme_id, citizen_id)
);

CREATE TABLE IF NOT EXISTS beneficiary_status_history (
    id BIGSERIAL PRIMARY KEY,
    beneficiary_id BIGINT NOT NULL REFERENCES beneficiary(id),
    previous_status VARCHAR(20),
    new_status VARCHAR(20) NOT NULL,
    actor VARCHAR(160) NOT NULL,
    details VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS disbursement (
    id BIGSERIAL PRIMARY KEY,
    beneficiary_id BIGINT NOT NULL REFERENCES beneficiary(id),
    scheme_id BIGINT NOT NULL REFERENCES welfare_scheme(id),
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    payment_period VARCHAR(7) NOT NULL,
    status VARCHAR(20) NOT NULL,
    reference VARCHAR(80) UNIQUE,
    created_by VARCHAR(160) NOT NULL,
    approved_by VARCHAR(160),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    paid_at TIMESTAMP,
    failure_reason VARCHAR(1000)
);

CREATE TABLE IF NOT EXISTS disbursement_outbox (
    id BIGSERIAL PRIMARY KEY,
    disbursement_id BIGINT NOT NULL UNIQUE REFERENCES disbursement(id),
    message_key VARCHAR(120) NOT NULL,
    payload VARCHAR(8000) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(1000),
    next_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_disbursement_active_beneficiary_period
    ON disbursement(beneficiary_id, payment_period)
    WHERE status IN ('PENDING', 'PAID');
CREATE INDEX IF NOT EXISTS idx_disbursement_scheme_status
    ON disbursement(scheme_id, status);

CREATE TABLE IF NOT EXISTS department_budget (
    id BIGSERIAL PRIMARY KEY,
    department VARCHAR(120) NOT NULL,
    fiscal_year VARCHAR(7) NOT NULL,
    allocated_amount NUMERIC(19,2) NOT NULL CHECK (allocated_amount > 0),
    spent_amount NUMERIC(19,2) NOT NULL DEFAULT 0 CHECK (spent_amount >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_budget_department_year UNIQUE (department, fiscal_year)
);

CREATE TABLE IF NOT EXISTS expense (
    id BIGSERIAL PRIMARY KEY,
    budget_id BIGINT NOT NULL REFERENCES department_budget(id),
    category VARCHAR(80) NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    description VARCHAR(1000) NOT NULL,
    source_type VARCHAR(20) NOT NULL,
    source_ref VARCHAR(120) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS audit_log (
    id BIGSERIAL PRIMARY KEY,
    actor VARCHAR(160) NOT NULL,
    action VARCHAR(80) NOT NULL,
    entity VARCHAR(100) NOT NULL,
    entity_id VARCHAR(80) NOT NULL,
    details VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_welfare_scheme_status ON welfare_scheme(status);
CREATE INDEX IF NOT EXISTS idx_beneficiary_scheme_status ON beneficiary(scheme_id, status);
CREATE INDEX IF NOT EXISTS idx_beneficiary_citizen ON beneficiary(citizen_id);
CREATE INDEX IF NOT EXISTS idx_beneficiary_history_beneficiary ON beneficiary_status_history(beneficiary_id, created_at);
CREATE INDEX IF NOT EXISTS idx_disbursement_beneficiary_period ON disbursement(beneficiary_id, payment_period);
CREATE INDEX IF NOT EXISTS idx_disbursement_outbox_pending ON disbursement_outbox(published_at, next_attempt_at);
CREATE INDEX IF NOT EXISTS idx_budget_fiscal_year ON department_budget(fiscal_year);
CREATE INDEX IF NOT EXISTS idx_expense_budget_created ON expense(budget_id, created_at);
CREATE INDEX IF NOT EXISTS idx_expense_budget_category ON expense(budget_id, category);
