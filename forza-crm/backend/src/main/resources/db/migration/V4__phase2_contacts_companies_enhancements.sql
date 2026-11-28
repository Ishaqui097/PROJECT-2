ALTER TABLE companies
    ADD COLUMN IF NOT EXISTS phone VARCHAR(40),
    ADD COLUMN IF NOT EXISTS address VARCHAR(255),
    ADD COLUMN IF NOT EXISTS owner_subject VARCHAR(255);

CREATE TABLE IF NOT EXISTS contact_timeline_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    contact_id UUID NOT NULL REFERENCES contacts(id) ON DELETE CASCADE,
    event_type VARCHAR(40) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    actor_subject VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS contact_timeline_org_contact_idx
    ON contact_timeline_events (organization_id, contact_id, created_at DESC);
