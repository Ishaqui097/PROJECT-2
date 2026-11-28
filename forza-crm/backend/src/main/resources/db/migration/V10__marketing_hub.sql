CREATE TABLE IF NOT EXISTS marketing_brand_profiles (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    brand_name VARCHAR(180) NOT NULL,
    tagline VARCHAR(240),
    primary_color VARCHAR(32) NOT NULL DEFAULT '#147d68',
    secondary_color VARCHAR(32) NOT NULL DEFAULT '#172733',
    logo_url VARCHAR(500),
    tone_of_voice VARCHAR(180) NOT NULL DEFAULT 'Clear, authoritative, customer-centric',
    target_audience VARCHAR(1000),
    messaging_guidelines VARCHAR(4000),
    approved_claims VARCHAR(4000),
    forbidden_terms VARCHAR(1000),
    is_default BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by_subject VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_brand_org ON marketing_brand_profiles(organization_id);

CREATE TABLE IF NOT EXISTS marketing_brand_assets (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    brand_profile_id UUID REFERENCES marketing_brand_profiles(id) ON DELETE SET NULL,
    name VARCHAR(180) NOT NULL,
    asset_type VARCHAR(40) NOT NULL,
    url VARCHAR(500),
    content_text VARCHAR(4000),
    tags VARCHAR(300),
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_brand_assets_org ON marketing_brand_assets(organization_id);

CREATE TABLE IF NOT EXISTS marketing_segments (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    target_entity VARCHAR(30) NOT NULL DEFAULT 'ALL',
    criteria_json VARCHAR(4000) NOT NULL DEFAULT '{}',
    is_dynamic BOOLEAN NOT NULL DEFAULT TRUE,
    last_evaluated_count INTEGER NOT NULL DEFAULT 0,
    last_evaluated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_segments_org ON marketing_segments(organization_id);

CREATE TABLE IF NOT EXISTS marketing_campaigns (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    channel VARCHAR(40) NOT NULL,
    objective VARCHAR(40) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    budget NUMERIC(14,2) NOT NULL DEFAULT 0,
    actual_spend NUMERIC(14,2) NOT NULL DEFAULT 0,
    start_date DATE,
    end_date DATE,
    owner_subject VARCHAR(255),
    target_segment_id UUID REFERENCES marketing_segments(id) ON DELETE SET NULL,
    utm_campaign VARCHAR(140),
    description VARCHAR(4000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_campaigns_org ON marketing_campaigns(organization_id);

CREATE TABLE IF NOT EXISTS marketing_campaign_members (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID NOT NULL REFERENCES marketing_campaigns(id) ON DELETE CASCADE,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    deal_id UUID REFERENCES deals(id) ON DELETE SET NULL,
    touch_type VARCHAR(40) NOT NULL DEFAULT 'MULTI_TOUCH',
    attributed_weight NUMERIC(5,2) NOT NULL DEFAULT 1.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_camp_members_camp ON marketing_campaign_members(organization_id, campaign_id);

CREATE TABLE IF NOT EXISTS marketing_consent_preferences (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email VARCHAR(320),
    phone VARCHAR(40),
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    email_opted_in BOOLEAN NOT NULL DEFAULT TRUE,
    sms_opted_in BOOLEAN NOT NULL DEFAULT TRUE,
    suppressed BOOLEAN NOT NULL DEFAULT FALSE,
    suppression_reason VARCHAR(240),
    consent_source VARCHAR(120),
    consented_at TIMESTAMPTZ,
    unsubscribed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_consent_org_email ON marketing_consent_preferences(organization_id, email);

CREATE TABLE IF NOT EXISTS marketing_integrations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    provider_key VARCHAR(60) NOT NULL,
    category VARCHAR(30) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'NOT_CONFIGURED',
    config_json VARCHAR(4000) NOT NULL DEFAULT '{}',
    has_credentials BOOLEAN NOT NULL DEFAULT FALSE,
    status_message VARCHAR(500),
    last_checked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (organization_id, provider_key)
);

CREATE TABLE IF NOT EXISTS marketing_email_templates (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(60) NOT NULL DEFAULT 'NURTURE',
    subject_line VARCHAR(240) NOT NULL,
    preview_text VARCHAR(240),
    body_html TEXT NOT NULL,
    body_text TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_email_tpl_org ON marketing_email_templates(organization_id);

CREATE TABLE IF NOT EXISTS marketing_email_campaigns (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    segment_id UUID REFERENCES marketing_segments(id) ON DELETE SET NULL,
    template_id UUID REFERENCES marketing_email_templates(id) ON DELETE SET NULL,
    name VARCHAR(180) NOT NULL,
    subject_line VARCHAR(240) NOT NULL,
    from_name VARCHAR(120) NOT NULL,
    from_email VARCHAR(320) NOT NULL,
    reply_to VARCHAR(320),
    body_html TEXT NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    scheduled_at TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    recipient_count INTEGER NOT NULL DEFAULT 0,
    sent_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    suppressed_count INTEGER NOT NULL DEFAULT 0,
    open_count INTEGER NOT NULL DEFAULT 0,
    click_count INTEGER NOT NULL DEFAULT 0,
    bounce_count INTEGER NOT NULL DEFAULT 0,
    unsubscribe_count INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_email_camp_org ON marketing_email_campaigns(organization_id);

CREATE TABLE IF NOT EXISTS marketing_email_deliveries (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    email_campaign_id UUID NOT NULL REFERENCES marketing_email_campaigns(id) ON DELETE CASCADE,
    recipient_email VARCHAR(320) NOT NULL,
    recipient_name VARCHAR(180),
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    status VARCHAR(40) NOT NULL,
    error_message VARCHAR(500),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_email_deliv_camp ON marketing_email_deliveries(organization_id, email_campaign_id);

CREATE TABLE IF NOT EXISTS marketing_sms_campaigns (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    segment_id UUID REFERENCES marketing_segments(id) ON DELETE SET NULL,
    name VARCHAR(180) NOT NULL,
    message_body VARCHAR(640) NOT NULL,
    sender_id VARCHAR(60),
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    scheduled_at TIMESTAMPTZ,
    sent_at TIMESTAMPTZ,
    recipient_count INTEGER NOT NULL DEFAULT 0,
    sent_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    opted_out_count INTEGER NOT NULL DEFAULT 0,
    last_error VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_sms_camp_org ON marketing_sms_campaigns(organization_id);

CREATE TABLE IF NOT EXISTS marketing_sms_deliveries (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    sms_campaign_id UUID NOT NULL REFERENCES marketing_sms_campaigns(id) ON DELETE CASCADE,
    recipient_phone VARCHAR(40) NOT NULL,
    recipient_name VARCHAR(180),
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    status VARCHAR(40) NOT NULL,
    error_message VARCHAR(500),
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS marketing_aeo_topics (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    topic_prompt VARCHAR(500) NOT NULL,
    target_brand VARCHAR(180) NOT NULL,
    competitors VARCHAR(500),
    target_url VARCHAR(500),
    visibility_status VARCHAR(40) NOT NULL DEFAULT 'NOT_MEASURED',
    citation_score INTEGER,
    ai_recommendations VARCHAR(4000),
    last_analyzed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_aeo_org ON marketing_aeo_topics(organization_id);

CREATE TABLE IF NOT EXISTS marketing_seo_items (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    item_type VARCHAR(30) NOT NULL DEFAULT 'KEYWORD',
    keyword_or_url VARCHAR(500) NOT NULL,
    page_title VARCHAR(240),
    meta_description VARCHAR(500),
    target_keyword VARCHAR(180),
    intent_type VARCHAR(40) NOT NULL DEFAULT 'COMMERCIAL',
    search_volume_est INTEGER,
    difficulty_est INTEGER,
    seo_health_score INTEGER NOT NULL DEFAULT 0,
    recommendations VARCHAR(4000),
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_seo_org ON marketing_seo_items(organization_id);

CREATE TABLE IF NOT EXISTS marketing_ad_campaigns (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    platform VARCHAR(40) NOT NULL,
    external_account_id VARCHAR(120),
    name VARCHAR(180) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    data_source VARCHAR(30) NOT NULL DEFAULT 'MANUAL_ESTIMATE',
    budget NUMERIC(14,2) NOT NULL DEFAULT 0,
    spend NUMERIC(14,2) NOT NULL DEFAULT 0,
    impressions BIGINT NOT NULL DEFAULT 0,
    clicks BIGINT NOT NULL DEFAULT 0,
    conversions INTEGER NOT NULL DEFAULT 0,
    utm_campaign VARCHAR(140),
    start_date DATE,
    end_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_ads_org ON marketing_ad_campaigns(organization_id);

CREATE TABLE IF NOT EXISTS marketing_events (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    title VARCHAR(180) NOT NULL,
    event_type VARCHAR(30) NOT NULL DEFAULT 'WEBINAR',
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ,
    location_or_url VARCHAR(500),
    capacity INTEGER,
    owner_subject VARCHAR(255),
    description VARCHAR(4000),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_events_org ON marketing_events(organization_id);

CREATE TABLE IF NOT EXISTS marketing_event_registrations (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    event_id UUID NOT NULL REFERENCES marketing_events(id) ON DELETE CASCADE,
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    attendee_name VARCHAR(180) NOT NULL,
    attendee_email VARCHAR(320) NOT NULL,
    company_name VARCHAR(180),
    status VARCHAR(30) NOT NULL DEFAULT 'REGISTERED',
    followup_task_created BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_event_regs_event ON marketing_event_registrations(organization_id, event_id);

CREATE TABLE IF NOT EXISTS marketing_ctas (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    name VARCHAR(180) NOT NULL,
    cta_type VARCHAR(30) NOT NULL DEFAULT 'BUTTON',
    headline VARCHAR(240),
    button_text VARCHAR(80) NOT NULL,
    destination_url VARCHAR(500),
    embed_slug VARCHAR(120) NOT NULL,
    capture_fields_json VARCHAR(2000) NOT NULL DEFAULT '["firstName","lastName","email","companyName"]',
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    views_count BIGINT NOT NULL DEFAULT 0,
    clicks_count BIGINT NOT NULL DEFAULT 0,
    submissions_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (organization_id, embed_slug)
);
CREATE INDEX IF NOT EXISTS idx_mkt_ctas_org ON marketing_ctas(organization_id);

CREATE TABLE IF NOT EXISTS marketing_buyer_intent_signals (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    campaign_id UUID REFERENCES marketing_campaigns(id) ON DELETE SET NULL,
    signal_type VARCHAR(50) NOT NULL,
    signal_source VARCHAR(120) NOT NULL,
    category VARCHAR(30) NOT NULL DEFAULT 'EVALUATION',
    strength_score INTEGER NOT NULL DEFAULT 50,
    summary VARCHAR(500) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_intent_org ON marketing_buyer_intent_signals(organization_id, occurred_at DESC);

CREATE TABLE IF NOT EXISTS marketing_lead_scoring_rules (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    category VARCHAR(30) NOT NULL,
    condition_field VARCHAR(60) NOT NULL,
    operator VARCHAR(30) NOT NULL,
    condition_value VARCHAR(240),
    points INTEGER NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_score_rules_org ON marketing_lead_scoring_rules(organization_id);

CREATE TABLE IF NOT EXISTS marketing_lead_score_history (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    lead_id UUID NOT NULL REFERENCES leads(id) ON DELETE CASCADE,
    previous_score INTEGER NOT NULL,
    new_score INTEGER NOT NULL,
    explanation VARCHAR(2000) NOT NULL,
    triggered_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_mkt_score_hist_lead ON marketing_lead_score_history(organization_id, lead_id, created_at DESC);
