-- =====================================================================
-- V4 — AI classification columns on grievances
-- Populated asynchronously by the AI microservice; all columns nullable
-- so the backend can save a grievance even if the AI service is down.
-- =====================================================================

ALTER TABLE user_applications
    ADD COLUMN IF NOT EXISTS ai_suggested_department VARCHAR(64),
    ADD COLUMN IF NOT EXISTS ai_suggested_priority   VARCHAR(16),
    ADD COLUMN IF NOT EXISTS ai_sentiment            VARCHAR(16),
    ADD COLUMN IF NOT EXISTS ai_summary              TEXT,
    ADD COLUMN IF NOT EXISTS ai_confidence           DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS ai_analyzed_at          TIMESTAMP;
