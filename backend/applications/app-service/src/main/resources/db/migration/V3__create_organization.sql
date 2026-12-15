-- FR-ACC-009: the organization (Organization of MODELO-LOGICO), module organization. The installation
-- creates it without a name; the name and the rest of the business profile arrive with FR-ORG-004.
CREATE SCHEMA organization;

CREATE TABLE organization.organization (
    -- Generated here: UUID.randomUUID() reads /dev/urandom, a blocking call on the reactive thread.
    id     uuid         NOT NULL DEFAULT gen_random_uuid(),
    -- NULL until the business profile is completed.
    name   varchar(150),
    status varchar(20)  NOT NULL,
    CONSTRAINT organization_pk PRIMARY KEY (id),
    CONSTRAINT organization_name_ck CHECK (name IS NULL OR btrim(name) <> ''),
    CONSTRAINT organization_status_ck CHECK (status IN ('ACTIVE'))
);
