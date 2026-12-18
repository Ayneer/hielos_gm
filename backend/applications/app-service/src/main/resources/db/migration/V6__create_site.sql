-- FR-ORG-003: the sites of the organization (Site of MODELO-LOGICO), module organization. Only the
-- administrator creates and edits them. The organization is in the same module, so it has a foreign key.
CREATE TABLE organization.site (
    -- Generated here: UUID.randomUUID() reads /dev/urandom, a blocking call on the reactive thread.
    id              uuid         NOT NULL DEFAULT gen_random_uuid(),
    organization_id uuid         NOT NULL,
    -- Saved without spaces around it (SiteNameValue).
    name            varchar(100) NOT NULL,
    status          varchar(20)  NOT NULL,
    -- Optimistic lock (ADR-001, section 4): it grows by one with each change.
    version         bigint       NOT NULL DEFAULT 0,
    CONSTRAINT site_pk PRIMARY KEY (id),
    CONSTRAINT site_organization_fk FOREIGN KEY (organization_id) REFERENCES organization.organization (id),
    CONSTRAINT site_name_ck CHECK (name = btrim(name) AND name <> ''),
    CONSTRAINT site_status_ck CHECK (status IN ('ACTIVE')),
    CONSTRAINT site_version_ck CHECK (version >= 0)
);

-- One name per organization without regard to capital letters (SITE_NAME_TAKEN).
CREATE UNIQUE INDEX site_name_uk ON organization.site (organization_id, lower(name));
