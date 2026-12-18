-- CR-27 (FN-ADM-ASSET-03/04): a reservation belongs to a booking, a contract or a customer; who made it,
-- who handed the item over, and what was noted on return. Existing reservations keep NULL.
ALTER TABLE asset_reservations
    ADD COLUMN contract_id  UUID REFERENCES contracts (id),
    ADD COLUMN lead_id      UUID REFERENCES leads (id),
    ADD COLUMN created_by   UUID REFERENCES users (id),
    ADD COLUMN picked_up_at TIMESTAMPTZ,
    ADD COLUMN picked_up_by UUID REFERENCES users (id),
    ADD COLUMN return_note  VARCHAR(200);
CREATE INDEX idx_asset_reservations_booking ON asset_reservations (booking_id);
CREATE INDEX idx_asset_reservations_contract ON asset_reservations (contract_id);
