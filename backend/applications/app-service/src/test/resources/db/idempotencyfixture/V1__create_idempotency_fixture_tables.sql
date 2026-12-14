-- NFR-DATA-003: sample sales of the idempotency tests. Only the tests create this table.
CREATE TABLE sales_idempotency_fixture.sale (
    id              bigserial     PRIMARY KEY,
    organization_id uuid          NOT NULL,
    customer        varchar(100)  NOT NULL,
    amount          numeric(19,2) NOT NULL,
    created_at      timestamptz   NOT NULL
);
