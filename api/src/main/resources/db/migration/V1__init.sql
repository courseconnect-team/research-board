CREATE EXTENSION IF NOT EXISTS citext;

-- ---------------------------------------------------------------------------
-- Reference data
-- ---------------------------------------------------------------------------
CREATE TABLE department (
    id        text PRIMARY KEY,          -- lowercase slug, e.g. 'cise'
    code      text NOT NULL UNIQUE,      -- short label, e.g. 'CISE'
    full_name text NOT NULL UNIQUE
);

INSERT INTO department (id, code, full_name) VALUES
    ('cise',      'CISE',      'Computer and Information Sciences and Engineering'),
    ('ece',       'ECE',       'Electrical and Computer Engineering'),
    ('education', 'Education', 'Engineering Education'),
    ('mse',       'MSE',       'Materials Science and Engineering'),
    ('mae',       'MAE',       'Mechanical and Aerospace Engineering'),
    ('cce',       'CCE',       'Civil and Coastal Engineering'),
    ('cheme',     'ChemE',     'Chemical Engineering'),
    ('bme',       'BME',       'Biomedical Engineering'),
    ('ise',       'ISE',       'Industrial and Systems Engineering'),
    ('ees',       'EES',       'Environmental Engineering Sciences');

-- ---------------------------------------------------------------------------
-- Users (identity comes from Firebase; roles live here)
-- ---------------------------------------------------------------------------
CREATE TABLE app_user (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    firebase_uid    text NOT NULL UNIQUE,
    email           citext NOT NULL UNIQUE,
    first_name      text,
    last_name       text,
    role            text NOT NULL DEFAULT 'STUDENT'
                    CHECK (role IN ('STUDENT', 'FACULTY', 'ADMIN')),
    department_id   text REFERENCES department (id),
    phone           text,
    degree          text,
    gpa             numeric(3, 2) CHECK (gpa BETWEEN 0 AND 4),
    graduation_date date,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

-- Faculty sign-ups wait here until an admin approves or denies them.
CREATE TABLE faculty_request (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       uuid NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    department_id text NOT NULL REFERENCES department (id),
    title         text NOT NULL,
    note          text,
    status        text NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'APPROVED', 'DENIED')),
    reviewed_by   uuid REFERENCES app_user (id),
    reviewed_at   timestamptz,
    denial_reason text,
    created_at    timestamptz NOT NULL DEFAULT now()
);

-- At most one open request per user; decided requests stay as history.
CREATE UNIQUE INDEX uq_faculty_request_pending
    ON faculty_request (user_id) WHERE status = 'PENDING';
CREATE INDEX ix_faculty_request_status ON faculty_request (status, created_at);

-- ---------------------------------------------------------------------------
-- Listings
-- ---------------------------------------------------------------------------
CREATE TABLE listing (
    id                       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    title                    text NOT NULL,
    description              text NOT NULL,
    department_id            text NOT NULL REFERENCES department (id),
    image_url                text,
    nature_of_job            text,
    compensation             text,
    faculty_contact          text,
    phd_student_contact      text,
    application_deadline     date,
    hours_per_week           text,
    prerequisites            text,
    application_requirements text,
    website                  text,
    owner_id                 uuid NOT NULL REFERENCES app_user (id),
    created_at               timestamptz NOT NULL DEFAULT now(),
    updated_at               timestamptz NOT NULL DEFAULT now(),
    deleted_at               timestamptz
);

CREATE INDEX ix_listing_department ON listing (department_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_listing_owner ON listing (owner_id);

CREATE TABLE listing_term (
    listing_id uuid NOT NULL REFERENCES listing (id) ON DELETE CASCADE,
    term       text NOT NULL,
    PRIMARY KEY (listing_id, term)
);

CREATE TABLE listing_student_level (
    listing_id uuid NOT NULL REFERENCES listing (id) ON DELETE CASCADE,
    level      text NOT NULL
               CHECK (level IN ('Freshman', 'Sophomore', 'Junior', 'Senior', 'Graduate')),
    PRIMARY KEY (listing_id, level)
);

CREATE TABLE listing_faculty_member (
    listing_id uuid NOT NULL REFERENCES listing (id) ON DELETE CASCADE,
    user_id    uuid NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    PRIMARY KEY (listing_id, user_id)
);

-- ---------------------------------------------------------------------------
-- Applications
-- ---------------------------------------------------------------------------
CREATE TABLE application (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id   uuid NOT NULL REFERENCES listing (id) ON DELETE CASCADE,
    applicant_id uuid NOT NULL REFERENCES app_user (id) ON DELETE CASCADE,
    status       text NOT NULL DEFAULT 'PENDING'
                 CHECK (status IN ('PENDING', 'APPROVED', 'DENIED')),
    answers      jsonb NOT NULL DEFAULT '{}'::jsonb,
    resume_url   text,
    submitted_at timestamptz NOT NULL DEFAULT now(),
    decided_at   timestamptz,
    decided_by   uuid REFERENCES app_user (id),
    -- One application per user per listing, permanently (no re-apply).
    CONSTRAINT uq_application_listing_applicant UNIQUE (listing_id, applicant_id)
);

CREATE INDEX ix_application_applicant ON application (applicant_id);
CREATE INDEX ix_application_listing_status ON application (listing_id, status);
