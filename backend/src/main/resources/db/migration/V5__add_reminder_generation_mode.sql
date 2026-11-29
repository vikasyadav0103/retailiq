ALTER TABLE retailiq.payment_reminders
 ADD COLUMN generation_mode VARCHAR(12) NOT NULL DEFAULT 'TEMPLATE'
 CHECK (generation_mode IN ('TEMPLATE','LLM'));
