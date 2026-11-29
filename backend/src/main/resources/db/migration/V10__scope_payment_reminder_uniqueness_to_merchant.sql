-- Scope reminder draft uniqueness to the merchant as well as the receivable/type.
-- V9 is already used on master for append-only audit triggers; this migration is V10.
ALTER TABLE retailiq.payment_reminders
    DROP CONSTRAINT uk_payment_reminders_receivable_type;

ALTER TABLE retailiq.payment_reminders
    ADD CONSTRAINT uk_payment_reminders_merchant_receivable_type
    UNIQUE (merchant_id, receivable_id, reminder_type);
