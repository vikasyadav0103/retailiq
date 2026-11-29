CREATE TABLE retailiq.recommendations (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
 recommendation_key VARCHAR(180) NOT NULL, category VARCHAR(40) NOT NULL,
 priority VARCHAR(12) NOT NULL CHECK(priority IN ('P1','P2','P3','P4')),
 priority_rank INTEGER NOT NULL CHECK(priority_rank BETWEEN 1 AND 4),
 title VARCHAR(180) NOT NULL, description VARCHAR(2000) NOT NULL, evidence_json TEXT NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','APPROVED','REJECTED','COMPLETED')),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uk_recommendations_merchant_key UNIQUE(merchant_id,recommendation_key)
);
CREATE INDEX ix_recommendations_merchant_status_priority ON retailiq.recommendations(merchant_id,status,priority_rank,created_at DESC);
CREATE TABLE retailiq.recommendation_events (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
 recommendation_id UUID NOT NULL REFERENCES retailiq.recommendations(id) ON DELETE RESTRICT,
 event_type VARCHAR(30) NOT NULL, from_status VARCHAR(20), to_status VARCHAR(20) NOT NULL,
 actor_type VARCHAR(30) NOT NULL DEFAULT 'MERCHANT_DEMO',
 occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_recommendation_events_merchant_recommendation ON retailiq.recommendation_events(merchant_id,recommendation_id,occurred_at);
