BEGIN;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rental_web') THEN
        CREATE ROLE rental_web LOGIN;
    END IF;
END;
$$;

GRANT CONNECT ON DATABASE tourist_equipment TO rental_web;
GRANT USAGE ON SCHEMA public TO rental_web;
GRANT SELECT, INSERT, UPDATE ON clients, equipment, rentals TO rental_web;
GRANT USAGE, SELECT ON SEQUENCE clients_id_seq, equipment_id_seq, rentals_id_seq TO rental_web;
GRANT SELECT ON audit_log TO rental_web;

COMMIT;
