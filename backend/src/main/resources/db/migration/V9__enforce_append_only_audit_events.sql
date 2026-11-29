-- Lifecycle audit records are append-only. Corrections must be represented by a new event.
CREATE OR REPLACE FUNCTION retailiq.reject_audit_event_mutation()
RETURNS trigger
LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'Audit events are append-only; % is not permitted', TG_OP
        USING ERRCODE = '55000';
END;
$$;

CREATE TRIGGER trg_recommendation_events_append_only
BEFORE UPDATE OR DELETE ON retailiq.recommendation_events
FOR EACH ROW EXECUTE FUNCTION retailiq.reject_audit_event_mutation();

CREATE TRIGGER trg_payment_reminder_events_append_only
BEFORE UPDATE OR DELETE ON retailiq.payment_reminder_events
FOR EACH ROW EXECUTE FUNCTION retailiq.reject_audit_event_mutation();
