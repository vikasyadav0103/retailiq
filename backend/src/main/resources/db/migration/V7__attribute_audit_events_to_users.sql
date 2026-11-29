ALTER TABLE retailiq.recommendation_events
 ADD COLUMN actor_user_id UUID NULL REFERENCES retailiq.merchant_users(id) ON DELETE SET NULL;
ALTER TABLE retailiq.payment_reminder_events
 ADD COLUMN actor_user_id UUID NULL REFERENCES retailiq.merchant_users(id) ON DELETE SET NULL;
CREATE INDEX idx_recommendation_events_actor ON retailiq.recommendation_events(actor_user_id);
CREATE INDEX idx_payment_reminder_events_actor ON retailiq.payment_reminder_events(actor_user_id);
