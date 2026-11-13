-- =====================================================================
-- V2 — Departments reference table + role column rework
-- =====================================================================

-- Fixed catalog of government departments. Grievances and officers reference by code.
CREATE TABLE IF NOT EXISTS departments (
    id          SERIAL       PRIMARY KEY,
    code        VARCHAR(32)  UNIQUE NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Normalise legacy role values -> new values (PUBLIC/STAFF -> CITIZEN/OFFICER).
UPDATE users SET role = 'CITIZEN' WHERE role IN ('PUBLIC', '0');
UPDATE users SET role = 'OFFICER' WHERE role IN ('STAFF',  '1');
UPDATE users SET role = 'ADMIN'   WHERE role IN ('2');
UPDATE users SET role = 'CITIZEN' WHERE role IS NULL OR role = '';

-- Add check constraint on role.
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_chk;
ALTER TABLE users
    ADD CONSTRAINT users_role_chk CHECK (role IN ('CITIZEN','OFFICER','ADMIN'));

-- Officer profile now references departments by FK.
ALTER TABLE officer_profile
    ADD CONSTRAINT officer_profile_dept_fk
    FOREIGN KEY (department_id) REFERENCES departments(id);
