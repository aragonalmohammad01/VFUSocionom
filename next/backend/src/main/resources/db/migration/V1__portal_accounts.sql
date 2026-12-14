CREATE TABLE portal_accounts (
    email text NOT NULL CHECK (email <> ''),
    role text NOT NULL CHECK (role IN ('ADMIN', 'STUDENT', 'VFU_SAMORDNARE', 'HANDLEDARE')),
    password_hash text,
    PRIMARY KEY (email, role)
);

CREATE UNIQUE INDEX portal_single_admin ON portal_accounts (role) WHERE role = 'ADMIN';
