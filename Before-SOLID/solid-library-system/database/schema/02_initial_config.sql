-- =============================================================================
-- Initial Reference Configuration (Roles & Default Application Settings)
-- Safe to run repeatedly (idempotent ON CONFLICT DO NOTHING).
-- =============================================================================

INSERT INTO roles (role_name, description)
VALUES
    ('ADMIN', 'Full system access including settings and user management'),
    ('LIBRARIAN', 'Daily catalog, member, borrowing, return, and fine operations')
ON CONFLICT (role_name) DO NOTHING;

INSERT INTO library_settings (setting_key, setting_value, description)
VALUES
    ('library.name', 'University Central Library', 'Display name of the library'),
    ('library.address', 'Academic Block A, Campus Road', 'Physical address of the library'),
    ('library.contact_email', 'library@university.edu', 'Library support contact email'),
    ('borrowing.default_loan_days', '14', 'Default borrowing period in days'),
    ('borrowing.max_active_loans_per_member', '5', 'Maximum concurrent active loans per member'),
    ('fine.policy_type', 'STANDARD', 'Active fine policy: STANDARD, TIERED, or GRACE_PERIOD'),
    ('fine.daily_rate', '1.50', 'Base overdue fine per day'),
    ('fine.grace_days', '1', 'Grace period in days when GRACE_PERIOD policy is active'),
    ('fine.max_fine_cap', '50.00', 'Maximum fine cap per overdue loan')
ON CONFLICT (setting_key) DO NOTHING;
