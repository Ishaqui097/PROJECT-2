CREATE TABLE crm_workflows (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    name VARCHAR(160) NOT NULL,
    trigger_type VARCHAR(60) NOT NULL,
    condition_value VARCHAR(120),
    action_type VARCHAR(60) NOT NULL,
    action_payload VARCHAR(500) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX crm_workflows_org_trigger_idx
    ON crm_workflows (organization_id, trigger_type, is_active);

CREATE TABLE crm_workflow_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    workflow_id UUID NOT NULL REFERENCES crm_workflows(id) ON DELETE CASCADE,
    trigger_type VARCHAR(60) NOT NULL,
    target_entity VARCHAR(40) NOT NULL,
    target_id UUID NOT NULL,
    status VARCHAR(30) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX crm_workflow_runs_org_created_idx
    ON crm_workflow_runs (organization_id, created_at DESC);

CREATE TABLE crm_notifications (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    recipient_subject VARCHAR(255),
    title VARCHAR(180) NOT NULL,
    body VARCHAR(500) NOT NULL,
    href VARCHAR(255),
    is_read BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX crm_notifications_org_created_idx
    ON crm_notifications (organization_id, is_read, created_at DESC);
