-- CR-25 (FN-ADM-CRM-01/02): who looks after a customer, and the customer's contact history.
-- NULL: not handed to anyone (customers from before this migration, or created by an account without a staff profile)
ALTER TABLE leads ADD COLUMN assignee_id UUID REFERENCES staff_members (id);
CREATE INDEX idx_leads_assignee ON leads (assignee_id);
CREATE INDEX idx_contracts_lead ON contracts (lead_id);

CREATE TABLE lead_activities (
    id          UUID PRIMARY KEY,
    studio_id   UUID        NOT NULL REFERENCES studios (id),
    lead_id     UUID        NOT NULL REFERENCES leads (id) ON DELETE CASCADE,
    -- CALL | ZALO | MEETING | NOTE written by a person, SYSTEM written by the app
    channel     VARCHAR(20) NOT NULL,
    content     VARCHAR(500) NOT NULL,
    -- NULL: demo data
    actor_id    UUID REFERENCES users (id),
    -- Order of writing: two entries of one transaction can share created_at
    seq         BIGINT      NOT NULL GENERATED ALWAYS AS IDENTITY,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_lead_activities_lead ON lead_activities (lead_id, seq);
CREATE INDEX idx_lead_activities_studio ON lead_activities (studio_id);
