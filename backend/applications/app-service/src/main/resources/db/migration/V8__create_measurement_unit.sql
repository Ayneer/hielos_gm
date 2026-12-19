-- FR-CAT-004: the measurement units of each organization (MeasurementUnit of MODELO-LOGICO), module
-- catalog. The code brings none: each organization configures its own. The organization of another
-- module is referenced by id without a foreign key, because each module owns its tables (ADR-001,
-- section 1).
CREATE SCHEMA catalog;

CREATE TABLE catalog.measurement_unit (
    -- Generated here: UUID.randomUUID() reads /dev/urandom, a blocking call on the reactive thread.
    id              uuid        NOT NULL DEFAULT gen_random_uuid(),
    organization_id uuid        NOT NULL,
    -- Saved without spaces around it (MeasurementUnitNameValue).
    name            varchar(50) NOT NULL,
    -- Saved without spaces around it (MeasurementUnitSymbolValue).
    symbol          varchar(10) NOT NULL,
    status          varchar(20) NOT NULL,
    -- Optimistic lock (ADR-001, section 4): it grows by one with each change.
    version         bigint      NOT NULL DEFAULT 0,
    CONSTRAINT measurement_unit_pk PRIMARY KEY (id),
    CONSTRAINT measurement_unit_name_ck CHECK (name = btrim(name) AND name <> ''),
    CONSTRAINT measurement_unit_symbol_ck CHECK (symbol = btrim(symbol) AND symbol <> ''),
    CONSTRAINT measurement_unit_status_ck CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT measurement_unit_version_ck CHECK (version >= 0)
);

-- One name and one symbol per organization without regard to capital letters
-- (MEASUREMENT_UNIT_NAME_TAKEN, MEASUREMENT_UNIT_SYMBOL_TAKEN).
CREATE UNIQUE INDEX measurement_unit_name_uk ON catalog.measurement_unit (organization_id, lower(name));
CREATE UNIQUE INDEX measurement_unit_symbol_uk ON catalog.measurement_unit (organization_id, lower(symbol));

-- The storage locations created with FR-ORG-002 were in the fixed code KG. Each organization that has
-- any gets the unit "Kilogramo (kg)" of its own, and its storage locations point to it.
INSERT INTO catalog.measurement_unit (organization_id, name, symbol, status)
SELECT DISTINCT organization_id, 'Kilogramo', 'kg', 'ACTIVE'
FROM organization.storage_location;

ALTER TABLE organization.storage_location ADD COLUMN unit_id uuid;

UPDATE organization.storage_location l
SET unit_id = u.id
FROM catalog.measurement_unit u
WHERE u.organization_id = l.organization_id AND u.name = 'Kilogramo';

-- The unit of the catalog replaces the fixed code; the check of the code goes with its column.
ALTER TABLE organization.storage_location ALTER COLUMN unit_id SET NOT NULL;
ALTER TABLE organization.storage_location DROP COLUMN inventory_unit;

-- FR-CAT-004: whether a unit is used is asked by organization and unit, in every site.
CREATE INDEX storage_location_unit_ix ON organization.storage_location (organization_id, unit_id);
