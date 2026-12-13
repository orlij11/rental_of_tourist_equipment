CREATE TABLE audit_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    actor TEXT NOT NULL,
    entity TEXT NOT NULL CHECK (entity IN ('clients', 'equipment', 'rentals')),
    entity_id BIGINT NOT NULL,
    action TEXT NOT NULL CHECK (action IN ('CREATE', 'RETURN', 'CORRECT')),
    previous_due_date DATE,
    new_due_date DATE
);

CREATE FUNCTION public.log_rental_change() RETURNS trigger
    LANGUAGE plpgsql
    SECURITY DEFINER
    SET search_path = pg_catalog, public
AS $$
DECLARE
    actor_name TEXT := COALESCE(NULLIF(current_setting('rental.actor', true), ''), session_user);
    action_name TEXT := 'CREATE';
    old_date DATE;
    new_date DATE;
BEGIN
    IF TG_OP = 'UPDATE' THEN
        IF OLD IS NOT DISTINCT FROM NEW THEN
            RETURN NEW;
        END IF;
        action_name := 'CORRECT';
        IF TG_TABLE_NAME = 'rentals' THEN
            IF OLD.status = 'ACTIVE' AND NEW.status = 'RETURNED' THEN
                action_name := 'RETURN';
            ELSIF OLD.planned_return_date <> NEW.planned_return_date THEN
                old_date := OLD.planned_return_date;
                new_date := NEW.planned_return_date;
            END IF;
        END IF;
    END IF;
    INSERT INTO public.audit_log(actor, entity, entity_id, action, previous_due_date, new_due_date)
    VALUES (actor_name, TG_TABLE_NAME, NEW.id, action_name, old_date, new_date);
    RETURN NEW;
END;
$$;

CREATE TRIGGER clients_audit AFTER INSERT OR UPDATE ON clients
    FOR EACH ROW EXECUTE FUNCTION public.log_rental_change();
CREATE TRIGGER equipment_audit AFTER INSERT OR UPDATE ON equipment
    FOR EACH ROW EXECUTE FUNCTION public.log_rental_change();
CREATE TRIGGER rentals_audit AFTER INSERT OR UPDATE ON rentals
    FOR EACH ROW EXECUTE FUNCTION public.log_rental_change();

REVOKE EXECUTE ON FUNCTION public.log_rental_change() FROM PUBLIC;
