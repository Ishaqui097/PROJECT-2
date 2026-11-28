ALTER TABLE app_users
    ADD COLUMN IF NOT EXISTS signup_notified_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS ai_audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    actor_subject VARCHAR(255) NOT NULL,
    prompt VARCHAR(2000) NOT NULL,
    tools_used VARCHAR(500),
    action_executed VARCHAR(120),
    provider VARCHAR(60) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS ai_audit_org_created_idx
    ON ai_audit_logs (organization_id, created_at DESC);
