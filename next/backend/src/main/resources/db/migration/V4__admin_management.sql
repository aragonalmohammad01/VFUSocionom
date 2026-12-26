CREATE TABLE coordinator_profiles (
    email text PRIMARY KEY,
    role text NOT NULL DEFAULT 'VFU_SAMORDNARE' CHECK (role = 'VFU_SAMORDNARE'),
    full_name text NOT NULL CHECK (btrim(full_name) <> ''),
    phone_number text NOT NULL DEFAULT '',
    region_id bigint NOT NULL REFERENCES study_regions,
    FOREIGN KEY (email, role) REFERENCES portal_accounts (email, role) ON DELETE CASCADE
);

CREATE TABLE supervisor_profiles (
    email text PRIMARY KEY,
    role text NOT NULL DEFAULT 'HANDLEDARE' CHECK (role = 'HANDLEDARE'),
    full_name text NOT NULL CHECK (btrim(full_name) <> ''),
    phone_number text NOT NULL DEFAULT '',
    FOREIGN KEY (email, role) REFERENCES portal_accounts (email, role) ON DELETE CASCADE
);

CREATE TABLE registration_tokens (
    token_hash text PRIMARY KEY,
    email text NOT NULL,
    role text NOT NULL CHECK (role IN ('VFU_SAMORDNARE', 'HANDLEDARE')),
    expires_at timestamptz NOT NULL,
    FOREIGN KEY (email, role) REFERENCES portal_accounts (email, role) ON DELETE CASCADE
);

CREATE INDEX registration_tokens_account ON registration_tokens (email, role);

CREATE TABLE portal_content (
    content_key text PRIMARY KEY CHECK (content_key IN
        ('student_first', 'student_status', 'supervisor_first', 'coordinator_first')),
    body text NOT NULL DEFAULT ''
);

CREATE TABLE supervisor_files (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    filename text NOT NULL,
    content_type text NOT NULL,
    content bytea NOT NULL CHECK (octet_length(content) BETWEEN 1 AND 10485760),
    uploaded_at timestamptz NOT NULL DEFAULT now()
);
