CREATE TABLE deals (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    title VARCHAR(180) NOT NULL,
    pipeline_name VARCHAR(80) NOT NULL DEFAULT 'Sales Pipeline',
    stage VARCHAR(30) NOT NULL DEFAULT 'QUALIFICATION' CHECK (stage IN ('QUALIFICATION', 'DISCOVERY', 'PROPOSAL', 'NEGOTIATION', 'CLOSED_WON', 'CLOSED_LOST')),
    amount NUMERIC(15, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(10) NOT NULL DEFAULT 'USD',
    probability INTEGER NOT NULL DEFAULT 20 CHECK (probability >= 0 AND probability <= 100),
    expected_close_date DATE,
    owner_subject VARCHAR(255),
    loss_reason VARCHAR(500),
    notes VARCHAR(4000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT deals_title_nonblank CHECK (length(trim(title)) > 0)
);

CREATE INDEX deals_org_stage_idx ON deals (organization_id, stage);
CREATE INDEX deals_org_updated_idx ON deals (organization_id, updated_at DESC);

CREATE TABLE activities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    type VARCHAR(20) NOT NULL CHECK (type IN ('TASK', 'CALL', 'MEETING', 'FOLLOW_UP')),
    subject VARCHAR(180) NOT NULL,
    description VARCHAR(4000),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    due_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    owner_subject VARCHAR(255),
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    deal_id UUID REFERENCES deals(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT activities_subject_nonblank CHECK (length(trim(subject)) > 0)
);

CREATE INDEX activities_org_status_due_idx ON activities (organization_id, status, due_at);
CREATE INDEX activities_org_deal_idx ON activities (organization_id, deal_id);
CREATE INDEX activities_org_contact_idx ON activities (organization_id, contact_id);
