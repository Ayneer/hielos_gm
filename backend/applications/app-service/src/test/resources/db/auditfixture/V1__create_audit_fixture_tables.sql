-- NFR-SEC-004: sample payments of the audit tests. Only the tests create this table.
CREATE TABLE finance_audit_fixture.payment (
    id     bigint        PRIMARY KEY,
    amount numeric(19,2) NOT NULL
);
