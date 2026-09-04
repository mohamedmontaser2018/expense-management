-- ============================================================
-- Reference data: roles, permissions, categories, policies, demo users
-- Demo password for all seeded users is "Password123!" (BCrypt hash below)
-- ============================================================

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'System administrator'),
    ('EMPLOYEE', 'Regular employee submitting expenses'),
    ('MANAGER', 'First-line approver'),
    ('FINANCE', 'Finance / second-line approver, executes payment');

INSERT INTO permissions (name, description) VALUES
    ('EXPENSE_CREATE', 'Create expense reports and lines'),
    ('EXPENSE_SUBMIT', 'Submit an expense report for approval'),
    ('EXPENSE_APPROVE_MANAGER', 'Approve/reject at manager stage'),
    ('EXPENSE_APPROVE_FINANCE', 'Approve/reject at finance stage'),
    ('EXPENSE_PAY', 'Mark an approved report as paid'),
    ('POLICY_MANAGE', 'Create/edit spending policies'),
    ('USER_MANAGE', 'Manage users and roles');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE (r.name = 'ADMIN')
   OR (r.name = 'EMPLOYEE' AND p.name IN ('EXPENSE_CREATE', 'EXPENSE_SUBMIT'))
   OR (r.name = 'MANAGER' AND p.name IN ('EXPENSE_CREATE', 'EXPENSE_SUBMIT', 'EXPENSE_APPROVE_MANAGER'))
   OR (r.name = 'FINANCE' AND p.name IN ('EXPENSE_APPROVE_FINANCE', 'EXPENSE_PAY'));

-- password hash = BCrypt("Password123!")
INSERT INTO users (username, email, password_hash, full_name, created_by, updated_by) VALUES
    ('admin', 'admin@expensemgmt.local', '$2b$10$z3Ajphai7fhXX8sQew40JOIfi1gRSWvvReyCIGWsDk62jEn399qWq', 'System Admin', 'system', 'system'),
    ('employee1', 'employee1@expensemgmt.local', '$2b$10$z3Ajphai7fhXX8sQew40JOIfi1gRSWvvReyCIGWsDk62jEn399qWq', 'Employee One', 'system', 'system'),
    ('manager1', 'manager1@expensemgmt.local', '$2b$10$z3Ajphai7fhXX8sQew40JOIfi1gRSWvvReyCIGWsDk62jEn399qWq', 'Manager One', 'system', 'system'),
    ('manager2', 'manager2@expensemgmt.local', '$2b$10$z3Ajphai7fhXX8sQew40JOIfi1gRSWvvReyCIGWsDk62jEn399qWq', 'Manager Two', 'system', 'system'),
    ('finance1', 'finance1@expensemgmt.local', '$2b$10$z3Ajphai7fhXX8sQew40JOIfi1gRSWvvReyCIGWsDk62jEn399qWq', 'Finance One', 'system', 'system');

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r
WHERE (u.username = 'admin' AND r.name = 'ADMIN')
   OR (u.username = 'employee1' AND r.name = 'EMPLOYEE')
   OR (u.username = 'manager1' AND r.name = 'MANAGER')
   OR (u.username = 'manager2' AND r.name = 'MANAGER')
   OR (u.username = 'finance1' AND r.name = 'FINANCE');

INSERT INTO expense_categories (code, name, description, created_by, updated_by) VALUES
    ('HOTEL', 'Hotel / Lodging', 'Hotel and lodging expenses', 'system', 'system'),
    ('MEALS', 'Meals', 'Meals and per-diem food expenses', 'system', 'system'),
    ('TRANSPORT', 'Transport', 'Taxi, ride-share, mileage', 'system', 'system'),
    ('FLIGHT', 'Flights', 'Air travel', 'system', 'system'),
    ('OFFICE_SUPPLIES', 'Office Supplies', 'Miscellaneous office supplies', 'system', 'system'),
    ('ENTERTAINMENT', 'Client Entertainment', 'Client meals / entertainment', 'system', 'system');

-- Spending policies (amounts in cents; EGP). Data-driven: category + optional role.
INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_NIGHT', 300000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'HOTEL';

INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_DAY', 50000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'MEALS';

INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_TRANSACTION', 40000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'TRANSPORT';

INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_TRANSACTION', 1500000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'FLIGHT';

INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_TRANSACTION', 20000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'OFFICE_SUPPLIES';

INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, NULL, 'PER_TRANSACTION', 100000, 'EGP', 'system', 'system' FROM expense_categories c WHERE c.code = 'ENTERTAINMENT';

-- A stricter, role-specific override: managers get a higher hotel limit than the
-- default (demonstrates role-specific policy lookup taking precedence).
INSERT INTO spending_policies (category_id, role_id, period, limit_amount_cents, currency, created_by, updated_by)
SELECT c.id, r.id, 'PER_NIGHT', 450000, 'EGP', 'system', 'system'
FROM expense_categories c, roles r WHERE c.code = 'HOTEL' AND r.name = 'MANAGER';
