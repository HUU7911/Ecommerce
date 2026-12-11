CREATE TABLE payment_methods (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    provider VARCHAR(30) NOT NULL,
    method VARCHAR(30) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL,
    payment_code VARCHAR(50) NOT NULL UNIQUE,
    provider VARCHAR(30) NOT NULL,
    method VARCHAR(30) NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    qr_content TEXT,
    qr_url TEXT,
    expires_at TIMESTAMPTZ,
    paid_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_payment_order ON payments(order_id);
CREATE INDEX idx_payment_status ON payments(status);
CREATE INDEX idx_payment_created ON payments(created_at);

CREATE TABLE payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    payment_id UUID NOT NULL REFERENCES payments(id),
    provider VARCHAR(30) NOT NULL,
    provider_transaction_id VARCHAR(150) NOT NULL,
    bank_reference VARCHAR(150),
    bank_code VARCHAR(30),
    bank_account VARCHAR(50),
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0),
    transfer_content TEXT,
    transaction_time TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_provider_transaction
        UNIQUE(provider, provider_transaction_id)
);

CREATE INDEX idx_transaction_payment
    ON payment_transactions(payment_id);

CREATE INDEX idx_transaction_time
    ON payment_transactions(transaction_time);

CREATE TABLE webhook_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider VARCHAR(30) NOT NULL,
    event_id VARCHAR(150) NOT NULL,
    event_type VARCHAR(50),
    payload JSONB NOT NULL,
    processing_status VARCHAR(30) NOT NULL DEFAULT 'RECEIVED',
    received_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMPTZ,
    error_message TEXT,
    CONSTRAINT uk_webhook_provider_event
        UNIQUE(provider, event_id)
);

CREATE INDEX idx_webhook_status
    ON webhook_events(processing_status);

CREATE INDEX idx_webhook_received
    ON webhook_events(received_at);

INSERT INTO payment_methods(code, name, provider, method)
VALUES (
    'VIETQR',
    'VietQR Bank Transfer',
    'VIETQR',
    'BANK_TRANSFER'
);