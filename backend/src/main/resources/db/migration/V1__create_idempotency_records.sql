-- NFR-DATA-003: keys already used and the original result of their requests (ADR-001, section 4).
-- One row per organization and key. The row is written in the same transaction as the effects of the
-- request, so a request that is undone leaves no key behind and its retry runs again.
CREATE SCHEMA idempotency;

CREATE TABLE idempotency.idempotency_record (
    organization_id     uuid         NOT NULL,
    idempotency_key     uuid         NOT NULL,
    operation           varchar(100) NOT NULL,
    request_fingerprint char(64)     NOT NULL,
    -- JSON of the original result; NULL when the operation returned nothing.
    result              jsonb,
    created_at          timestamptz  NOT NULL,
    CONSTRAINT idempotency_record_pk PRIMARY KEY (organization_id, idempotency_key)
);
