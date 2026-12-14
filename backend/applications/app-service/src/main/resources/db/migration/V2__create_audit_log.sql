-- NFR-SEC-004: the audit log (AuditLog of MODELO-LOGICO). Each event is written in the same
-- transaction as the action it records (ADR-001, section 4). The previous and new values hold only
-- the fields that changed. The table is append-only: a trigger rejects UPDATE, DELETE and TRUNCATE,
-- also for queries outside the application.
CREATE SCHEMA audit;

CREATE TABLE audit.audit_log (
    -- Generated here: UUID.randomUUID() reads /dev/urandom, a blocking call on the reactive thread.
    id             uuid         NOT NULL DEFAULT gen_random_uuid(),
    entity_type    varchar(100) NOT NULL,
    entity_id      varchar(100) NOT NULL,
    action         varchar(100) NOT NULL,
    previous_value jsonb        NOT NULL,
    new_value      jsonb        NOT NULL,
    created_by     uuid         NOT NULL,
    created_at     timestamptz  NOT NULL,
    -- NULL when the action needs no reason.
    reason         text,
    CONSTRAINT audit_log_pk PRIMARY KEY (id)
);

CREATE FUNCTION audit.reject_audit_log_change() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'audit.audit_log is append-only: % is not allowed', TG_OP;
END;
$$;

CREATE TRIGGER audit_log_no_update_or_delete
    BEFORE UPDATE OR DELETE ON audit.audit_log
    FOR EACH ROW EXECUTE FUNCTION audit.reject_audit_log_change();

CREATE TRIGGER audit_log_no_truncate
    BEFORE TRUNCATE ON audit.audit_log
    FOR EACH STATEMENT EXECUTE FUNCTION audit.reject_audit_log_change();
