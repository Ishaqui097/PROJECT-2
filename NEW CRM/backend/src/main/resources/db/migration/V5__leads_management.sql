CREATE TABLE leads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(320),
    phone VARCHAR(40),
    job_title VARCHAR(120),
    company_name VARCHAR(180),
    source VARCHAR(80),
    status VARCHAR(30) NOT NULL DEFAULT 'NEW' CHECK (status IN ('NEW', 'CONTACTED', 'QUALIFIED', 'UNQUALIFIED', 'CONVERTED')),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    score INTEGER NOT NULL DEFAULT 0 CHECK (score >= 0 AND score <= 100),
    notes VARCHAR(4000),
    owner_subject VARCHAR(255),
    converted_contact_id UUID REFERENCES contacts(id) ON DELETE SET NULL,
    converted_company_id UUID REFERENCES companies(id) ON DELETE SET NULL,
    converted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT leads_first_name_nonblank CHECK (length(trim(first_name)) > 0),
    CONSTRAINT leads_last_name_nonblank CHECK (length(trim(last_name)) > 0),
    CONSTRAINT leads_company_same_organization FOREIGN KEY (organization_id, company_id)
        REFERENCES companies(organization_id, id) ON DELETE RESTRICT
);

CREATE INDEX leads_org_status_idx ON leads (organization_id, status);
CREATE INDEX leads_org_priority_idx ON leads (organization_id, priority);
CREATE INDEX leads_org_updated_idx ON leads (organization_id, updated_at DESC);
CREATE UNIQUE INDEX leads_org_email_uq ON leads (organization_id, lower(email)) WHERE email IS NOT NULL;
