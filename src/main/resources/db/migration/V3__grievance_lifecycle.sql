-- =====================================================================
-- V3 — Grievance lifecycle: status history + remarks + assigned officer
-- =====================================================================

-- Replace legacy `assignee` (int) with an officer FK.
ALTER TABLE user_applications
    ADD COLUMN IF NOT EXISTS assigned_officer_id UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS resolved_at         TIMESTAMP,
    ADD COLUMN IF NOT EXISTS closed_at           TIMESTAMP;

-- Append-only audit trail of every status transition.
CREATE TABLE IF NOT EXISTS grievance_status_history (
    id             UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    grievance_id   UUID        NOT NULL REFERENCES user_applications(id) ON DELETE CASCADE,
    from_status    VARCHAR(32),
    to_status      VARCHAR(32) NOT NULL,
    remarks        TEXT,
    changed_by     UUID        REFERENCES users(id),
    changed_at     TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Officer/citizen remarks thread attached to a grievance.
CREATE TABLE IF NOT EXISTS grievance_remark (
    id            UUID       PRIMARY KEY DEFAULT uuid_generate_v4(),
    grievance_id  UUID       NOT NULL REFERENCES user_applications(id) ON DELETE CASCADE,
    author_id     UUID       NOT NULL REFERENCES users(id),
    body          TEXT       NOT NULL,
    is_internal   BOOLEAN    NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Status constraint allowing the extended lifecycle values.
ALTER TABLE user_applications DROP CONSTRAINT IF EXISTS user_applications_status_chk;
ALTER TABLE user_applications
    ADD CONSTRAINT user_applications_status_chk CHECK (status IN (
        'DRAFT','PAYMENT_PENDING','SUBMITTED','UNDER_REVIEW','ASSIGNED',
        'IN_PROGRESS','RESOLVED','REJECTED','REOPENED','ESCALATED','CLOSED'
    ));
