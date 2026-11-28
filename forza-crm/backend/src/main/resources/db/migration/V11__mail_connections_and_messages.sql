CREATE TABLE mail_oauth_states (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    state_hash VARCHAR(64) NOT NULL UNIQUE,
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_subject VARCHAR(255) NOT NULL,
    provider VARCHAR(20) NOT NULL CHECK (provider IN ('GOOGLE', 'MICROSOFT')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX mail_oauth_states_expiry_idx ON mail_oauth_states(expires_at);

CREATE TABLE mail_accounts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_subject VARCHAR(255) NOT NULL,
    provider VARCHAR(20) NOT NULL CHECK (provider IN ('GOOGLE', 'MICROSOFT')),
    provider_account_id VARCHAR(320) NOT NULL,
    email_address VARCHAR(320) NOT NULL,
    display_name VARCHAR(240),
    refresh_token_ciphertext TEXT NOT NULL,
    scopes TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'CONNECTED' CHECK (status IN ('CONNECTED', 'RECONNECT_REQUIRED', 'DISCONNECTED')),
    last_synced_at TIMESTAMPTZ,
    sync_cursor TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT mail_accounts_provider_identity_uq UNIQUE (organization_id, user_subject, provider, provider_account_id)
);
CREATE INDEX mail_accounts_owner_idx ON mail_accounts(organization_id, user_subject, status);

CREATE TABLE mail_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_subject VARCHAR(255) NOT NULL,
    account_id UUID NOT NULL REFERENCES mail_accounts(id) ON DELETE CASCADE,
    provider_message_id VARCHAR(512) NOT NULL,
    thread_id VARCHAR(512),
    folder VARCHAR(30) NOT NULL DEFAULT 'INBOX' CHECK (folder IN ('INBOX', 'SENT', 'ARCHIVE', 'SPAM', 'TRASH', 'DRAFT', 'STARRED')),
    subject VARCHAR(998) NOT NULL DEFAULT '',
    sender_name VARCHAR(320),
    sender_email VARCHAR(320),
    to_recipients TEXT NOT NULL DEFAULT '[]',
    cc_recipients TEXT NOT NULL DEFAULT '[]',
    received_at TIMESTAMPTZ NOT NULL,
    body_text TEXT NOT NULL DEFAULT '',
    body_html TEXT NOT NULL DEFAULT '',
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    is_starred BOOLEAN NOT NULL DEFAULT FALSE,
    has_attachments BOOLEAN NOT NULL DEFAULT FALSE,
    crm_contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    crm_company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    crm_lead_id UUID REFERENCES leads(id) ON DELETE SET NULL,
    crm_deal_id UUID REFERENCES deals(id) ON DELETE SET NULL,
    synced_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT mail_messages_account_remote_uq UNIQUE (account_id, provider_message_id)
);
CREATE INDEX mail_messages_list_idx ON mail_messages(organization_id, user_subject, account_id, folder, received_at DESC);
CREATE INDEX mail_messages_thread_idx ON mail_messages(organization_id, user_subject, thread_id, received_at);
CREATE INDEX mail_messages_sender_idx ON mail_messages(organization_id, lower(sender_email));
CREATE INDEX mail_messages_search_idx ON mail_messages USING GIN (to_tsvector('simple', coalesce(subject,'') || ' ' || coalesce(sender_email,'') || ' ' || coalesce(body_text,'')));

CREATE TABLE mail_audit_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE CASCADE,
    user_subject VARCHAR(255) NOT NULL,
    account_id UUID REFERENCES mail_accounts(id) ON DELETE SET NULL,
    action VARCHAR(40) NOT NULL,
    outcome VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX mail_audit_events_scope_idx ON mail_audit_events(organization_id, user_subject, created_at DESC);
