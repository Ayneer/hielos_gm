-- FR-ORG-002: the storage locations of each site (StorageLocation of MODELO-LOGICO), module
-- organization. Each one belongs to one site and is only read from that site; only the administrator
-- creates them. Editing them and the checks against the stored inventory arrive with FR-ORG-001.
CREATE TABLE organization.storage_location (
    -- Generated here: UUID.randomUUID() reads /dev/urandom, a blocking call on the reactive thread.
    id              uuid           NOT NULL DEFAULT gen_random_uuid(),
    organization_id uuid           NOT NULL,
    site_id         uuid           NOT NULL,
    -- Saved without spaces around it (StorageLocationNameValue).
    name            varchar(100)   NOT NULL,
    inventory_unit  varchar(10)    NOT NULL,
    -- In the unit of the storage location; going over it is only warned (FR-INV-007).
    capacity        numeric(12, 3) NOT NULL,
    status          varchar(20)    NOT NULL,
    -- Optimistic lock (ADR-001, section 4): it grows by one with each change.
    version         bigint         NOT NULL DEFAULT 0,
    CONSTRAINT storage_location_pk PRIMARY KEY (id),
    CONSTRAINT storage_location_organization_fk FOREIGN KEY (organization_id)
        REFERENCES organization.organization (id),
    CONSTRAINT storage_location_site_fk FOREIGN KEY (site_id) REFERENCES organization.site (id),
    CONSTRAINT storage_location_name_ck CHECK (name = btrim(name) AND name <> ''),
    CONSTRAINT storage_location_unit_ck CHECK (inventory_unit IN ('KG')),
    CONSTRAINT storage_location_capacity_ck CHECK (capacity > 0),
    CONSTRAINT storage_location_status_ck CHECK (status IN ('ACTIVE')),
    CONSTRAINT storage_location_version_ck CHECK (version >= 0)
);

-- FR-ORG-002: every read names the organization and the site.
CREATE INDEX storage_location_site_ix ON organization.storage_location (organization_id, site_id);
