CREATE TABLE student_profiles (
    email text PRIMARY KEY,
    role text NOT NULL DEFAULT 'STUDENT' CHECK (role = 'STUDENT'),
    full_name text NOT NULL CHECK (btrim(full_name) <> ''),
    birth_year smallint NOT NULL CHECK (birth_year BETWEEN 1000 AND 9999),
    phone_number text NOT NULL DEFAULT '',
    FOREIGN KEY (email, role) REFERENCES portal_accounts (email, role) ON DELETE CASCADE
);

CREATE TABLE study_regions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE CHECK (btrim(name) <> '')
);

CREATE TABLE municipalities (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name text NOT NULL UNIQUE CHECK (btrim(name) <> '')
);

CREATE TABLE region_municipalities (
    region_id bigint REFERENCES study_regions,
    municipality_id bigint REFERENCES municipalities,
    PRIMARY KEY (region_id, municipality_id)
);

CREATE TABLE units (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    legacy_id bigint UNIQUE,
    name text NOT NULL,
    municipality_id bigint NOT NULL REFERENCES municipalities,
    description text NOT NULL DEFAULT ''
);

CREATE TABLE places (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    legacy_id bigint UNIQUE,
    unit_id bigint NOT NULL REFERENCES units,
    reserved boolean NOT NULL DEFAULT false
);

CREATE INDEX places_unit_id ON places (unit_id);

CREATE TABLE student_applications (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_email text NOT NULL UNIQUE REFERENCES student_profiles ON DELETE CASCADE,
    region_id bigint NOT NULL REFERENCES study_regions,
    personal_letter text NOT NULL CHECK (char_length(personal_letter) BETWEEN 2 AND 10000),
    registered_at timestamptz NOT NULL DEFAULT now(),
    submitted_at timestamptz
);

CREATE TABLE student_preferences (
    application_id bigint REFERENCES student_applications ON DELETE CASCADE,
    priority integer CHECK (priority > 0),
    unit_id bigint NOT NULL REFERENCES units,
    PRIMARY KEY (application_id, priority),
    UNIQUE (application_id, unit_id)
);

CREATE TABLE application_attachments (
    application_id bigint PRIMARY KEY REFERENCES student_applications ON DELETE CASCADE,
    pdf bytea NOT NULL CHECK (octet_length(pdf) BETWEEN 1 AND 5242880)
);

CREATE TABLE application_settings (
    singleton boolean PRIMARY KEY DEFAULT true CHECK (singleton),
    max_preferences integer NOT NULL CHECK (max_preferences > 0)
);

INSERT INTO application_settings (max_preferences) VALUES (10);

CREATE TABLE student_placements (
    application_id bigint PRIMARY KEY REFERENCES student_applications,
    place_id bigint NOT NULL UNIQUE REFERENCES places,
    published_at timestamptz
);

CREATE TABLE place_supervisors (
    place_id bigint REFERENCES places ON DELETE CASCADE,
    email text,
    full_name text NOT NULL,
    PRIMARY KEY (place_id, email)
);
