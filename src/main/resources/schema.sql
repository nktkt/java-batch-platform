CREATE TABLE IF NOT EXISTS batch_file_history (
    id BIGSERIAL PRIMARY KEY,
    business_date DATE NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_hash VARCHAR(64) NOT NULL,
    file_size BIGINT NOT NULL,
    total_record_count INTEGER NOT NULL DEFAULT 0,
    valid_record_count INTEGER NOT NULL DEFAULT 0,
    error_record_count INTEGER NOT NULL DEFAULT 0,
    skip_record_count INTEGER NOT NULL DEFAULT 0,
    header_valid BOOLEAN NOT NULL DEFAULT FALSE,
    received_at TIMESTAMP NOT NULL,
    processing_started_at TIMESTAMP,
    processing_ended_at TIMESTAMP,
    status VARCHAR(30) NOT NULL,
    source_path VARCHAR(500) NOT NULL,
    archive_path VARCHAR(500),
    error_path VARCHAR(500),
    error_file_path VARCHAR(500),
    actor_id VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_batch_file_history_name ON batch_file_history (file_name);
CREATE UNIQUE INDEX IF NOT EXISTS ux_batch_file_history_hash ON batch_file_history (file_hash);
CREATE INDEX IF NOT EXISTS ix_batch_file_history_business_date ON batch_file_history (business_date);
CREATE INDEX IF NOT EXISTS ix_batch_file_history_status ON batch_file_history (status);

CREATE TABLE IF NOT EXISTS batch_job_history (
    id BIGSERIAL PRIMARY KEY,
    spring_job_execution_id BIGINT,
    spring_job_instance_id BIGINT,
    job_name VARCHAR(100) NOT NULL,
    business_date DATE NOT NULL,
    target_file_name VARCHAR(255),
    actor_id VARCHAR(100) NOT NULL,
    parameters_json TEXT NOT NULL,
    file_hash VARCHAR(64),
    input_record_count INTEGER NOT NULL DEFAULT 0,
    success_count INTEGER NOT NULL DEFAULT 0,
    skip_count INTEGER NOT NULL DEFAULT 0,
    error_count INTEGER NOT NULL DEFAULT 0,
    insert_count INTEGER NOT NULL DEFAULT 0,
    update_count INTEGER NOT NULL DEFAULT 0,
    no_change_count INTEGER NOT NULL DEFAULT 0,
    execution_status VARCHAR(20) NOT NULL,
    result_code VARCHAR(50),
    message VARCHAR(500),
    started_at TIMESTAMP NOT NULL,
    ended_at TIMESTAMP,
    duration_millis BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS ix_batch_job_history_job_date ON batch_job_history (job_name, business_date);
CREATE INDEX IF NOT EXISTS ix_batch_job_history_execution ON batch_job_history (spring_job_execution_id);

CREATE TABLE IF NOT EXISTS batch_step_history (
    id BIGSERIAL PRIMARY KEY,
    batch_job_history_id BIGINT NOT NULL REFERENCES batch_job_history (id),
    spring_step_execution_id BIGINT,
    step_name VARCHAR(100) NOT NULL,
    read_count INTEGER NOT NULL DEFAULT 0,
    write_count INTEGER NOT NULL DEFAULT 0,
    skip_count INTEGER NOT NULL DEFAULT 0,
    commit_count INTEGER NOT NULL DEFAULT 0,
    rollback_count INTEGER NOT NULL DEFAULT 0,
    filter_count INTEGER NOT NULL DEFAULT 0,
    execution_status VARCHAR(20) NOT NULL,
    exit_code VARCHAR(50),
    started_at TIMESTAMP NOT NULL,
    ended_at TIMESTAMP,
    duration_millis BIGINT,
    message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS ix_batch_step_history_job_id ON batch_step_history (batch_job_history_id);

CREATE TABLE IF NOT EXISTS customer_data_staging (
    id BIGSERIAL PRIMARY KEY,
    file_history_id BIGINT NOT NULL REFERENCES batch_file_history (id),
    spring_job_execution_id BIGINT NOT NULL,
    line_number INTEGER NOT NULL,
    record_id VARCHAR(50) NOT NULL,
    customer_code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    source_updated_at TIMESTAMP NOT NULL,
    validation_status VARCHAR(20) NOT NULL,
    processing_status VARCHAR(20) NOT NULL,
    raw_record TEXT,
    processed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_customer_data_staging_file_record ON customer_data_staging (file_history_id, record_id);
CREATE INDEX IF NOT EXISTS ix_customer_data_staging_processing ON customer_data_staging (file_history_id, processing_status);
CREATE INDEX IF NOT EXISTS ix_customer_data_staging_customer_code ON customer_data_staging (customer_code);

CREATE TABLE IF NOT EXISTS customer_data (
    id BIGSERIAL PRIMARY KEY,
    customer_code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    source_record_id VARCHAR(50) NOT NULL,
    source_updated_at TIMESTAMP NOT NULL,
    last_file_history_id BIGINT NOT NULL REFERENCES batch_file_history (id),
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_customer_data_customer_code ON customer_data (customer_code);
CREATE INDEX IF NOT EXISTS ix_customer_data_status ON customer_data (status);
CREATE INDEX IF NOT EXISTS ix_customer_data_updated_at ON customer_data (source_updated_at);

CREATE TABLE IF NOT EXISTS record_error_history (
    id BIGSERIAL PRIMARY KEY,
    file_history_id BIGINT NOT NULL REFERENCES batch_file_history (id),
    spring_job_execution_id BIGINT NOT NULL,
    line_number INTEGER,
    field_name VARCHAR(100),
    error_type VARCHAR(50) NOT NULL,
    error_message VARCHAR(500) NOT NULL,
    raw_record TEXT,
    skipped BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS ix_record_error_history_file_id ON record_error_history (file_history_id);

CREATE TABLE IF NOT EXISTS job_execution_lock (
    id BIGSERIAL PRIMARY KEY,
    job_name VARCHAR(100) NOT NULL,
    business_date DATE NOT NULL,
    target_file_name VARCHAR(255),
    lock_owner VARCHAR(150) NOT NULL,
    spring_job_execution_id BIGINT NOT NULL,
    lock_status VARCHAR(20) NOT NULL,
    locked_at TIMESTAMP NOT NULL,
    lock_expires_at TIMESTAMP NOT NULL,
    released_at TIMESTAMP,
    message VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS ux_job_execution_lock_key
    ON job_execution_lock (job_name, business_date, COALESCE(target_file_name, ''));

CREATE INDEX IF NOT EXISTS ix_job_execution_lock_status ON job_execution_lock (lock_status, lock_expires_at);

CREATE TABLE IF NOT EXISTS report_history (
    id BIGSERIAL PRIMARY KEY,
    business_date DATE NOT NULL,
    spring_job_execution_id BIGINT NOT NULL,
    csv_file_name VARCHAR(255) NOT NULL,
    excel_file_name VARCHAR(255) NOT NULL,
    csv_file_path VARCHAR(500) NOT NULL,
    excel_file_path VARCHAR(500) NOT NULL,
    report_status VARCHAR(20) NOT NULL,
    summary_json TEXT NOT NULL,
    output_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS ix_report_history_business_date ON report_history (business_date);
