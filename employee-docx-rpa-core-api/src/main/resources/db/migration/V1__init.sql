CREATE TABLE employees (
    id BIGSERIAL PRIMARY KEY,
    employee_code VARCHAR(64) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    department VARCHAR(128),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE leave_balances (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employees(id),
    leave_type VARCHAR(64) NOT NULL,
    balance_days NUMERIC(8,2) NOT NULL DEFAULT 0,
    as_of_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_leave_balance UNIQUE (employee_id, leave_type, as_of_date)
);

CREATE TABLE leave_requests (
    id BIGSERIAL PRIMARY KEY,
    request_ref VARCHAR(64) NOT NULL UNIQUE,
    employee_id BIGINT REFERENCES employees(id),
    requester_name VARCHAR(255),
    requester_email VARCHAR(255) NOT NULL,
    source_channel VARCHAR(32) NOT NULL,
    source_message_id VARCHAR(255),
    email_subject VARCHAR(500),
    raw_body TEXT NOT NULL,
    leave_type VARCHAR(64),
    reason TEXT,
    requested_start_date DATE,
    requested_end_date DATE,
    requested_days NUMERIC(8,2),
    status VARCHAR(64) NOT NULL,
    final_decision VARCHAR(64),
    decision_reason TEXT,
    requires_document BOOLEAN NOT NULL DEFAULT FALSE,
    current_balance_days NUMERIC(8,2),
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    analyzed_at TIMESTAMPTZ,
    decided_at TIMESTAMPTZ,
    replied_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE leave_documents (
    id BIGSERIAL PRIMARY KEY,
    leave_request_id BIGINT NOT NULL REFERENCES leave_requests(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    mime_type VARCHAR(128) NOT NULL,
    storage_key VARCHAR(500) NOT NULL,
    file_size_bytes BIGINT,
    sha256_hash VARCHAR(128),
    document_type VARCHAR(64),
    extracted_subject_name VARCHAR(255),
    extracted_document_date DATE,
    validation_status VARCHAR(64),
    validation_notes TEXT,
    reviewed_by_agent BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE agent_runs (
    id BIGSERIAL PRIMARY KEY,
    leave_request_id BIGINT NOT NULL REFERENCES leave_requests(id) ON DELETE CASCADE,
    agent_name VARCHAR(128) NOT NULL,
    model_name VARCHAR(128),
    status VARCHAR(64) NOT NULL,
    request_payload JSONB NOT NULL,
    response_payload JSONB,
    recommendation_status VARCHAR(64),
    confidence_score NUMERIC(5,4),
    error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE leave_decision_audit (
    id BIGSERIAL PRIMARY KEY,
    leave_request_id BIGINT NOT NULL REFERENCES leave_requests(id) ON DELETE CASCADE,
    actor_type VARCHAR(32) NOT NULL,
    actor_id VARCHAR(128),
    action VARCHAR(64) NOT NULL,
    previous_status VARCHAR(64),
    new_status VARCHAR(64) NOT NULL,
    notes TEXT,
    metadata JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO employees (employee_code, full_name, email, department)
VALUES
    ('EMP-001', 'John Doe', 'john.doe@example.com', 'Operations'),
    ('EMP-002', 'Jane Smith', 'jane.smith@example.com', 'Nursing'),
    ('EMP-003', 'Lebo Mokoena', 'lebo.mokoena@example.com', 'Admin');

INSERT INTO leave_balances (employee_id, leave_type, balance_days, as_of_date)
SELECT id, 'annual', 15, CURRENT_DATE FROM employees;

INSERT INTO leave_balances (employee_id, leave_type, balance_days, as_of_date)
SELECT id, 'sick', 10, CURRENT_DATE FROM employees;

INSERT INTO leave_balances (employee_id, leave_type, balance_days, as_of_date)
SELECT id, 'family', 5, CURRENT_DATE FROM employees;
