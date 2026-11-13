-- =====================================================================
-- V6 — Seed catalogue data: departments + default admin
--
-- Default admin credentials:
--   email:    admin@grievance.local
--   password: Admin@12345    (bcrypt hashed below, cost 10)
-- Change this password immediately on first login.
-- The bcrypt hash was generated with BCryptPasswordEncoder(10).
-- =====================================================================

INSERT INTO departments (code, name, description) VALUES
    ('REVENUE',      'Revenue',          'Taxation, land records, revenue collection'),
    ('HEALTH',       'Health',           'Public hospitals, clinics, health schemes'),
    ('EDUCATION',    'Education',        'Government schools, scholarships, curricula'),
    ('PUBLIC_WORKS', 'Public Works',     'Roads, bridges, public construction'),
    ('POLICE',       'Police',           'Law and order, FIRs, public safety'),
    ('TRANSPORT',    'Transport',        'Public buses, vehicle registration, licensing'),
    ('WATER',        'Water Supply',     'Drinking water, water-supply issues'),
    ('SANITATION',   'Sanitation',       'Waste collection, drainage, cleanliness'),
    ('ELECTRICITY',  'Electricity',      'Power supply, billing, connections'),
    ('OTHER',        'Other / Unknown',  'Fallback bucket for unclassified grievances')
ON CONFLICT (code) DO NOTHING;

-- Seed admin (idempotent).
INSERT INTO users (id, email, password, firstname, lastname, role, is_enabled, created_at)
VALUES (
    uuid_generate_v4(),
    'admin@grievance.local',
    '$2b$10$rf9GQmG9dkNHPI.JppOxCuSJku37XYTkav9iqnHqCrGJwzT7FF7Fa',
    'System',
    'Admin',
    'ADMIN',
    TRUE,
    CURRENT_TIMESTAMP
) ON CONFLICT (email) DO NOTHING;
