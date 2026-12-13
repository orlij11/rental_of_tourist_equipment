CREATE TABLE clients (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name TEXT NOT NULL,
    phone TEXT NOT NULL
);

CREATE TABLE equipment (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name TEXT NOT NULL,
    inventory_number TEXT NOT NULL UNIQUE
);

CREATE TABLE rentals (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients(id),
    equipment_id BIGINT NOT NULL REFERENCES equipment(id),
    issue_date DATE NOT NULL,
    planned_return_date DATE NOT NULL,
    actual_return_date DATE,
    status TEXT NOT NULL DEFAULT 'ACTIVE',

    CHECK (planned_return_date >= issue_date),
    CHECK (
        (status = 'ACTIVE' AND actual_return_date IS NULL)
        OR
        (status = 'RETURNED' AND actual_return_date IS NOT NULL
            AND actual_return_date >= issue_date)
    )
);

CREATE UNIQUE INDEX one_active_rental_per_equipment
    ON rentals (equipment_id)
    WHERE status = 'ACTIVE';