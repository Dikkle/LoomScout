CREATE TABLE sales_prospects (
    id BIGSERIAL PRIMARY KEY,
    company_name VARCHAR(255) NOT NULL,
    domain VARCHAR(255),
    website VARCHAR(600),
    country VARCHAR(120) NOT NULL,
    customer_type VARCHAR(64),
    contact_name VARCHAR(160),
    contact_title VARCHAR(160),
    email VARCHAR(200),
    email_status VARCHAR(32),
    linkedin_url VARCHAR(600),
    apollo_person_id VARCHAR(80),
    source_type VARCHAR(32) NOT NULL,
    source_url VARCHAR(1000),
    evidence TEXT,
    score INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'NEW',
    last_contacted_at TIMESTAMPTZ,
    replied_at TIMESTAMPTZ,
    created_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_prospect_score CHECK (score BETWEEN 0 AND 100),
    CONSTRAINT ck_prospect_status CHECK (status IN ('NEW','QUALIFIED','READY','SENT','REPLIED','INTERESTED','NO_REPLY','REJECTED','UNSUBSCRIBED','INVALID'))
);
CREATE UNIQUE INDEX uq_prospect_domain ON sales_prospects (LOWER(domain)) WHERE domain IS NOT NULL;
CREATE UNIQUE INDEX uq_prospect_email ON sales_prospects (LOWER(email)) WHERE email IS NOT NULL;
CREATE INDEX idx_prospect_status_score ON sales_prospects (status, score DESC);

CREATE TABLE prospect_discovery_runs (
    id BIGSERIAL PRIMARY KEY,
    country VARCHAR(120) NOT NULL,
    keywords VARCHAR(500) NOT NULL,
    customer_type VARCHAR(64),
    job_titles VARCHAR(800),
    requested_count INTEGER NOT NULL,
    created_count INTEGER NOT NULL DEFAULT 0,
    updated_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'RUNNING',
    message VARCHAR(1000),
    created_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT ck_discovery_status CHECK (status IN ('RUNNING','DONE','FAILED'))
);

CREATE TABLE outreach_messages (
    id BIGSERIAL PRIMARY KEY,
    prospect_id BIGINT NOT NULL REFERENCES sales_prospects(id) ON DELETE CASCADE,
    direction VARCHAR(16) NOT NULL,
    status VARCHAR(16) NOT NULL,
    sender_email VARCHAR(200),
    recipient_email VARCHAR(200),
    subject VARCHAR(500) NOT NULL,
    body TEXT NOT NULL,
    message_id VARCHAR(500),
    in_reply_to VARCHAR(500),
    error_message VARCHAR(1000),
    sent_at TIMESTAMPTZ,
    received_at TIMESTAMPTZ,
    created_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_outreach_direction CHECK (direction IN ('OUTBOUND','INBOUND')),
    CONSTRAINT ck_outreach_status CHECK (status IN ('DRAFT','QUEUED','SENT','FAILED','RECEIVED','REPLIED'))
);
CREATE UNIQUE INDEX uq_outreach_message_id ON outreach_messages (message_id) WHERE message_id IS NOT NULL;
CREATE INDEX idx_outreach_queue ON outreach_messages (status, created_at);
CREATE INDEX idx_outreach_prospect ON outreach_messages (prospect_id, created_at DESC);

CREATE TABLE outreach_suppressions (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(200) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX uq_outreach_suppression_email ON outreach_suppressions (LOWER(email));
