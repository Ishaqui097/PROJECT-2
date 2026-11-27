CREATE TABLE companies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    name VARCHAR(180) NOT NULL,
    website VARCHAR(400),
    industry VARCHAR(120),
    company_size VARCHAR(20) CHECK (company_size IN ('MICRO', 'SMALL', 'MEDIUM', 'LARGE', 'ENTERPRISE')),
    city VARCHAR(100),
    state VARCHAR(100),
    country VARCHAR(100),
    description VARCHAR(4000),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT companies_name_nonblank CHECK (length(trim(name)) > 0),
    CONSTRAINT companies_org_id_unique UNIQUE (organization_id, id)
);

CREATE TABLE contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organization_id UUID NOT NULL REFERENCES organizations(id) ON DELETE RESTRICT,
    company_id UUID REFERENCES companies(id) ON DELETE RESTRICT,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(320),
    phone VARCHAR(40),
    job_title VARCHAR(120),
    source VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    notes VARCHAR(4000),
    assigned_user_subject VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT contacts_first_name_nonblank CHECK (length(trim(first_name)) > 0),
    CONSTRAINT contacts_last_name_nonblank CHECK (length(trim(last_name)) > 0),
    CONSTRAINT contacts_company_same_organization FOREIGN KEY (organization_id, company_id)
        REFERENCES companies(organization_id, id) ON DELETE RESTRICT
);

CREATE INDEX companies_org_name_idx ON companies (organization_id, lower(name));
CREATE INDEX companies_org_status_idx ON companies (organization_id, status);
CREATE INDEX contacts_org_name_idx ON contacts (organization_id, lower(last_name), lower(first_name));
CREATE INDEX contacts_org_status_idx ON contacts (organization_id, status);
CREATE INDEX contacts_org_company_idx ON contacts (organization_id, company_id);
CREATE INDEX contacts_org_updated_idx ON contacts (organization_id, updated_at DESC);
CREATE UNIQUE INDEX contacts_org_email_uq ON contacts (organization_id, lower(email)) WHERE email IS NOT NULL;
