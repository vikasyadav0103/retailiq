CREATE TABLE retailiq.merchant_users (
 id UUID PRIMARY KEY,
 merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE CASCADE,
 email VARCHAR(254) NOT NULL,
 password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(20) NOT NULL DEFAULT 'OWNER',
 enabled BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uk_merchant_users_email UNIQUE (email),
 CONSTRAINT ck_merchant_users_role CHECK (role IN ('OWNER','STAFF'))
);
CREATE INDEX idx_merchant_users_merchant_id ON retailiq.merchant_users(merchant_id);
