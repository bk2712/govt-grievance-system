-- =====================================================================
-- V5 — Performance indexes on hot filter columns
-- =====================================================================

CREATE INDEX IF NOT EXISTS idx_users_role                   ON users(role);
CREATE INDEX IF NOT EXISTS idx_users_email                  ON users(email);
CREATE INDEX IF NOT EXISTS idx_apps_user                    ON user_applications(user_id);
CREATE INDEX IF NOT EXISTS idx_apps_status                  ON user_applications(status);
CREATE INDEX IF NOT EXISTS idx_apps_priority                ON user_applications(priority);
CREATE INDEX IF NOT EXISTS idx_apps_department              ON user_applications(department_id);
CREATE INDEX IF NOT EXISTS idx_apps_assigned_officer        ON user_applications(assigned_officer_id);
CREATE INDEX IF NOT EXISTS idx_apps_created_at              ON user_applications(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_grievance_history_grievance  ON grievance_status_history(grievance_id);
CREATE INDEX IF NOT EXISTS idx_grievance_history_changed_at ON grievance_status_history(changed_at);
CREATE INDEX IF NOT EXISTS idx_grievance_remark_grievance   ON grievance_remark(grievance_id);
CREATE INDEX IF NOT EXISTS idx_tx_application               ON transactions(application_id);
CREATE INDEX IF NOT EXISTS idx_tx_status                    ON transactions(status);
CREATE INDEX IF NOT EXISTS idx_officer_profile_dept         ON officer_profile(department_id);
CREATE INDEX IF NOT EXISTS idx_officer_profile_user         ON officer_profile(user_id);
CREATE INDEX IF NOT EXISTS idx_otp_user                     ON otp_details(user_id);
CREATE INDEX IF NOT EXISTS idx_email_user                   ON email_details(user_id);
