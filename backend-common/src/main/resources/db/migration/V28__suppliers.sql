-- CR-17 (FN-ADM-SUP-01): the studio's own supplier book, and expenses paid to a supplier.
CREATE TABLE suppliers (
    id           UUID PRIMARY KEY,
    studio_id    UUID         NOT NULL REFERENCES studios (id),
    name         VARCHAR(200) NOT NULL,
    -- VENUE | RESTAURANT | MEDIA | MAKEUP | DECOR | OTHER
    category     VARCHAR(30)  NOT NULL,
    contact_name VARCHAR(100),
    phone        VARCHAR(20),
    has_zalo     BOOLEAN      NOT NULL DEFAULT FALSE,
    -- Address or area
    address      VARCHAR(255),
    links        VARCHAR(500)[] NOT NULL DEFAULT '{}',
    notes        VARCHAR(1000),
    -- Internal rating 1-5, NULL = not rated
    rating       INTEGER CHECK (rating BETWEEN 1 AND 5),
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_suppliers_studio ON suppliers (studio_id);

CREATE TABLE supplier_prices (
    supplier_id UUID          NOT NULL REFERENCES suppliers (id) ON DELETE CASCADE,
    position    INTEGER       NOT NULL,
    name        VARCHAR(200)  NOT NULL,
    price       NUMERIC(15,0) NOT NULL CHECK (price >= 0),
    -- e.g. /buổi, /người, /bàn; '' when none
    unit        VARCHAR(50)   NOT NULL,
    PRIMARY KEY (supplier_id, position)
);

-- Deleting a supplier keeps its expenses, unlinked
ALTER TABLE payment_transactions ADD COLUMN supplier_id UUID REFERENCES suppliers (id) ON DELETE SET NULL;
CREATE INDEX idx_payment_transactions_supplier ON payment_transactions (supplier_id);
