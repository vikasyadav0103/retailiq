CREATE TABLE retailiq.payment_reminders (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
 receivable_id UUID NOT NULL REFERENCES retailiq.receivables(id) ON DELETE RESTRICT,
 invoice_number VARCHAR(80) NOT NULL, customer_name VARCHAR(160),
 outstanding_amount NUMERIC(19,4) NOT NULL CHECK(outstanding_amount>0), currency_code VARCHAR(3) NOT NULL,
 due_date DATE NOT NULL, reminder_type VARCHAR(20) NOT NULL CHECK(reminder_type IN ('DUE_SOON','OVERDUE')),
 subject VARCHAR(180) NOT NULL, message_body VARCHAR(3000) NOT NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK(status IN ('PENDING','APPROVED','REJECTED')),
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uk_payment_reminders_receivable_type UNIQUE(receivable_id,reminder_type)
);
CREATE INDEX ix_payment_reminders_merchant_status_due ON retailiq.payment_reminders(merchant_id,status,due_date);
CREATE TABLE retailiq.payment_reminder_events (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL REFERENCES retailiq.merchants(id) ON DELETE RESTRICT,
 reminder_id UUID NOT NULL REFERENCES retailiq.payment_reminders(id) ON DELETE RESTRICT,
 event_type VARCHAR(30) NOT NULL, from_status VARCHAR(20), to_status VARCHAR(20) NOT NULL,
 actor_type VARCHAR(30) NOT NULL DEFAULT 'MERCHANT_DEMO',
 occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_payment_reminder_events_merchant_reminder ON retailiq.payment_reminder_events(merchant_id,reminder_id,occurred_at);
