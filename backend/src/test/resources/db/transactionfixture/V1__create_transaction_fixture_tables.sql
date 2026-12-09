-- NFR-DATA-002: sample tables of the transaction tests. They exist only in the tests; real tables
-- arrive with the requirement that needs them.

CREATE TABLE sales_fixture.sale (
    id      BIGSERIAL PRIMARY KEY,
    status  VARCHAR(20) NOT NULL,
    version BIGINT      NOT NULL
);

CREATE TABLE sales_fixture.stock (
    product_id BIGINT  PRIMARY KEY,
    quantity   INTEGER NOT NULL CHECK (quantity >= 0)
);

CREATE TABLE sales_fixture.audit_entry (
    id      BIGSERIAL PRIMARY KEY,
    sale_id BIGINT NOT NULL,
    note    TEXT   NOT NULL
);

CREATE TABLE finance_fixture.account (
    id      BIGINT        PRIMARY KEY,
    balance NUMERIC(14, 2) NOT NULL CHECK (balance >= 0),
    version BIGINT        NOT NULL
);

CREATE TABLE finance_fixture.cash_movement (
    id         BIGSERIAL      PRIMARY KEY,
    account_id BIGINT         NOT NULL REFERENCES finance_fixture.account (id),
    amount     NUMERIC(14, 2) NOT NULL
);
