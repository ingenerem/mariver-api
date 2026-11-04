DROP TABLE IF EXISTS income_records;
DROP TABLE IF EXISTS income_sources;

-- CREATE TABLE income_sources ...
CREATE TABLE income_sources (
    id BIGSERIAL PRIMARY KEY,
    user_id UUID NOT NULL,
    category VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    amount NUMERIC(12,2) NOT NULL,

    start_date DATE NOT NULL,
    interval_value INTEGER NOT NULL,
    interval_unit VARCHAR(20) NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_income_amount CHECK (amount > 0),
    CONSTRAINT chk_income_interval CHECK (interval_value > 0),

    CONSTRAINT fk_income_sources_user
        FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
);

-- CREATE TABLE income_records ...

CREATE TABLE income_records (
    id BIGSERIAL PRIMARY KEY,
    income_source_id BIGINT NOT NULL,

    expected_date DATE NOT NULL,
    expected_amount NUMERIC(12,2) NOT NULL,

    received BOOLEAN NOT NULL DEFAULT FALSE,
    received_amount NUMERIC(12,2),
    received_date DATE,

    transaction_id BIGINT,
    note VARCHAR(255),

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_income_records_source
        FOREIGN KEY (income_source_id)
        REFERENCES income_sources(id) ON DELETE CASCADE,

    CONSTRAINT fk_income_records_transaction
        FOREIGN KEY (transaction_id)
        REFERENCES transactions(id),

    CONSTRAINT chk_income_expected_amount
        CHECK (expected_amount > 0),

    CONSTRAINT chk_income_received_amount
        CHECK (received_amount IS NULL OR received_amount > 0),

    CONSTRAINT uq_income_source_expected_date
        UNIQUE (income_source_id, expected_date)
);
