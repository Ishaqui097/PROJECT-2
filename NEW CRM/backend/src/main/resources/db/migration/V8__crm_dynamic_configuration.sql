CREATE TABLE crm_config_options (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    category VARCHAR(60) NOT NULL,
    option_key VARCHAR(60) NOT NULL,
    label VARCHAR(120) NOT NULL,
    sort_order INTEGER NOT NULL DEFAULT 0,
    probability INTEGER,
    is_active BOOLEAN NOT NULL DEFAULT true,
    is_system BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT crm_config_options_unique UNIQUE (organization_id, category, option_key)
);

CREATE INDEX crm_config_options_org_cat_idx
    ON crm_config_options (organization_id, category, sort_order);

CREATE TABLE crm_custom_fields (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    entity_type VARCHAR(40) NOT NULL,
    field_key VARCHAR(60) NOT NULL,
    label VARCHAR(120) NOT NULL,
    field_type VARCHAR(30) NOT NULL,
    options_json VARCHAR(2000),
    is_required BOOLEAN NOT NULL DEFAULT false,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT crm_custom_fields_unique UNIQUE (organization_id, entity_type, field_key)
);

CREATE TABLE crm_workspace_settings (
    organization_id UUID PRIMARY KEY REFERENCES organizations(id) ON DELETE RESTRICT,
    default_currency VARCHAR(10) NOT NULL DEFAULT 'USD',
    default_pipeline_name VARCHAR(80) NOT NULL DEFAULT 'Sales Pipeline',
    dashboard_widgets VARCHAR(500) NOT NULL DEFAULT 'PIPELINE,WON_REVENUE,RECORDS,ACTIVITIES,RECENT_DEALS,UPCOMING_ACTIVITIES',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
