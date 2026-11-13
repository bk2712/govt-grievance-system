-- =====================================================================
-- V1 — Baseline schema (matches the entity model prior to lifecycle work)
-- ---------------------------------------------------------------------
-- If an existing database was created by Hibernate ddl-auto=update,
-- Flyway's `baseline-on-migrate=true` will skip V1 and mark the DB
-- as baselined; subsequent Vn files run on top.
-- =====================================================================

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ---- users ----------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id         UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    email      VARCHAR(255) UNIQUE NOT NULL,
    password   VARCHAR(255),
    firstname  VARCHAR(100),
    lastname   VARCHAR(100),
    phone      VARCHAR(20),
    dob        VARCHAR(32),
    address    VARCHAR(255),
    city       VARCHAR(100),
    state      VARCHAR(100),
    zip        INTEGER,
    role       VARCHAR(32)  NOT NULL DEFAULT 'CITIZEN',
    is_enabled BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    updated_by VARCHAR(255)
);

-- ---- user_applications (grievances) ---------------------------------
CREATE TABLE IF NOT EXISTS user_applications (
    id             UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id        UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title          TEXT        NOT NULL,
    description    TEXT        NOT NULL,
    department_id  INTEGER,
    priority       VARCHAR(16),
    status         VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    assignee       INTEGER,
    sla_hours      INTEGER,
    sla_deadline   TIMESTAMP,
    created_at     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP,
    updated_by     VARCHAR(255),
    other_details  VARCHAR(1024)
);

-- ---- officer_profile ------------------------------------------------
CREATE TABLE IF NOT EXISTS officer_profile (
    id            SERIAL       PRIMARY KEY,
    user_id       UUID         UNIQUE NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    department_id INTEGER,
    designation   VARCHAR(100),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP,
    updated_by    VARCHAR(255)
);

-- ---- documents (attachments) ---------------------------------------
CREATE TABLE IF NOT EXISTS documents (
    id                  UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_application_id UUID         NOT NULL REFERENCES user_applications(id) ON DELETE CASCADE,
    uploaded_by         VARCHAR(255),
    filename            VARCHAR(255),
    file_type           VARCHAR(100),
    file_url            VARCHAR(1024),
    size                INTEGER,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reference_type      VARCHAR(100)
);

-- ---- transactions ---------------------------------------------------
CREATE TABLE IF NOT EXISTS transactions (
    id              UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    application_id  UUID         NOT NULL REFERENCES user_applications(id) ON DELETE CASCADE,
    amount          DOUBLE PRECISION,
    total_amount    DOUBLE PRECISION,
    order_no        VARCHAR(100),
    status          VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP,
    payment_method  VARCHAR(32)
);

-- ---- otp_details ----------------------------------------------------
CREATE TABLE IF NOT EXISTS otp_details (
    id                  SERIAL      PRIMARY KEY,
    otp                 INTEGER     NOT NULL,
    otp_expiration_time TIMESTAMP   NOT NULL,
    type                VARCHAR(32),
    user_id             UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE
);

-- ---- email_details --------------------------------------------------
CREATE TABLE IF NOT EXISTS email_details (
    id          SERIAL       PRIMARY KEY,
    user_id     UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expire_at   TIMESTAMP,
    is_used     BOOLEAN      NOT NULL DEFAULT FALSE,
    description VARCHAR(1024),
    subject     VARCHAR(255)
);
