-- CR-21 (FN-ADM-CONTR-02): the history of a contract, and who recorded each cash-book entry.
CREATE TABLE contract_events (
    id          UUID PRIMARY KEY,
    studio_id   UUID        NOT NULL REFERENCES studios (id),
    contract_id UUID        NOT NULL REFERENCES contracts (id) ON DELETE CASCADE,
    -- NULL: the customer, on the public contract page
    actor_id    UUID REFERENCES users (id),
    description TEXT        NOT NULL,
    -- Order of writing: two events of one transaction can share created_at
    seq         BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_contract_events_contract ON contract_events (contract_id, seq);
CREATE INDEX idx_contract_events_studio ON contract_events (studio_id);

-- NULL on entries from before this migration
ALTER TABLE payment_transactions ADD COLUMN recorded_by UUID REFERENCES users (id);
CREATE INDEX idx_transactions_contract ON payment_transactions (contract_id);
