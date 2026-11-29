CREATE TABLE retailiq.refresh_tokens (
 id UUID PRIMARY KEY,
 family_id UUID NOT NULL,
 user_id UUID NOT NULL REFERENCES retailiq.merchant_users(id) ON DELETE CASCADE,
 token_hash VARCHAR(64) NOT NULL UNIQUE,
 expires_at TIMESTAMPTZ NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 revoked_at TIMESTAMPTZ NULL,
 replaced_by UUID NULL REFERENCES retailiq.refresh_tokens(id) ON DELETE SET NULL
);
CREATE INDEX idx_refresh_tokens_family ON retailiq.refresh_tokens(family_id);
CREATE INDEX idx_refresh_tokens_user ON retailiq.refresh_tokens(user_id);
CREATE INDEX idx_refresh_tokens_expiry ON retailiq.refresh_tokens(expires_at);