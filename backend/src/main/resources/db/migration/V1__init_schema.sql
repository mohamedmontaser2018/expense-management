-- ============================================================
-- Expense Management System - initial schema
-- Money is always stored as BIGINT cents. Never floating point.
-- ============================================================

-- ---------- RBAC ----------
CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL UNIQUE,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE roles (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(50) NOT NULL UNIQUE,
    description     VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE permissions (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    description     VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE user_roles (
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE role_permissions (
    role_id         BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,
    permission_id   BIGINT NOT NULL REFERENCES permissions(id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT REFERENCES users(id),
    entity          VARCHAR(100) NOT NULL,
    entity_id       BIGINT NOT NULL,
    action          VARCHAR(50) NOT NULL,
    old_value       TEXT,
    new_value       TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

-- ---------- Reference data ----------
CREATE TABLE expense_categories (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(50) NOT NULL UNIQUE,
    name            VARCHAR(100) NOT NULL,
    description     VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    created_by      VARCHAR(100),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_by      VARCHAR(100),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version         BIGINT NOT NULL DEFAULT 0
);

-- spending_policies: data-driven policy lookup by category (+ optional role).
-- A NULL role_id means the policy applies to all roles unless a more specific
-- role-scoped policy exists for the same category.
CREATE TABLE spending_policies (
    id                  BIGSERIAL PRIMARY KEY,
    category_id         BIGINT NOT NULL REFERENCES expense_categories(id),
    role_id             BIGINT REFERENCES roles(id),
    period              VARCHAR(30) NOT NULL, -- PER_DAY, PER_NIGHT, PER_TRANSACTION, PER_TRIP
    limit_amount_cents  BIGINT NOT NULL,
    currency            VARCHAR(3) NOT NULL DEFAULT 'EGP',
    effective_from      DATE NOT NULL DEFAULT CURRENT_DATE,
    effective_to        DATE,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_spending_policies_category ON spending_policies(category_id);
CREATE INDEX idx_spending_policies_role ON spending_policies(role_id);

-- ---------- Core workflow ----------
CREATE TABLE expense_reports (
    id                      BIGSERIAL PRIMARY KEY,
    user_id                 BIGINT NOT NULL REFERENCES users(id),
    title                   VARCHAR(255) NOT NULL,
    currency                VARCHAR(3) NOT NULL DEFAULT 'EGP',
    total_amount_cents      BIGINT NOT NULL DEFAULT 0,
    has_policy_violation    BOOLEAN NOT NULL DEFAULT FALSE,
    submitted_at            TIMESTAMP,
    manager_decided_at      TIMESTAMP,
    manager_decided_by      BIGINT REFERENCES users(id),
    finance_decided_at      TIMESTAMP,
    finance_decided_by      BIGINT REFERENCES users(id),
    paid_at                 TIMESTAMP,
    created_at              TIMESTAMP NOT NULL DEFAULT now(),
    created_by              VARCHAR(100),
    updated_at              TIMESTAMP NOT NULL DEFAULT now(),
    updated_by              VARCHAR(100),
    status                  VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    version                 BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_expense_reports_user ON expense_reports(user_id);
CREATE INDEX idx_expense_reports_status ON expense_reports(status);

CREATE TABLE expense_lines (
    id                          BIGSERIAL PRIMARY KEY,
    expense_report_id          BIGINT NOT NULL REFERENCES expense_reports(id) ON DELETE CASCADE,
    category_id                BIGINT NOT NULL REFERENCES expense_categories(id),
    description                VARCHAR(500),
    amount_cents                BIGINT NOT NULL,
    currency                    VARCHAR(3) NOT NULL DEFAULT 'EGP',
    expense_date                DATE NOT NULL,
    -- Policy evaluation is frozen at submission time - these columns are the
    -- captured snapshot and are never re-derived from the live policy table.
    policy_evaluated             BOOLEAN NOT NULL DEFAULT FALSE,
    policy_violation             BOOLEAN NOT NULL DEFAULT FALSE,
    applicable_policy_id         BIGINT REFERENCES spending_policies(id),
    policy_limit_cents_snapshot  BIGINT,
    policy_evaluated_at          TIMESTAMP,
    created_at                  TIMESTAMP NOT NULL DEFAULT now(),
    created_by                  VARCHAR(100),
    updated_at                  TIMESTAMP NOT NULL DEFAULT now(),
    updated_by                  VARCHAR(100),
    status                      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version                     BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_expense_lines_report ON expense_lines(expense_report_id);
CREATE INDEX idx_expense_lines_category ON expense_lines(category_id);

CREATE TABLE receipts (
    id                  BIGSERIAL PRIMARY KEY,
    expense_line_id     BIGINT NOT NULL REFERENCES expense_lines(id) ON DELETE CASCADE,
    file_name           VARCHAR(255) NOT NULL,
    content_type        VARCHAR(100) NOT NULL,
    file_size_bytes     BIGINT NOT NULL,
    storage_path        VARCHAR(500) NOT NULL,
    uploaded_at         TIMESTAMP NOT NULL DEFAULT now(),
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_receipts_line ON receipts(expense_line_id);

CREATE TABLE approval_history (
    id                  BIGSERIAL PRIMARY KEY,
    expense_report_id   BIGINT NOT NULL REFERENCES expense_reports(id) ON DELETE CASCADE,
    stage               VARCHAR(20) NOT NULL, -- MANAGER, FINANCE
    action              VARCHAR(20) NOT NULL, -- APPROVED, REJECTED
    actor_user_id        BIGINT NOT NULL REFERENCES users(id),
    comment             VARCHAR(1000),
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_approval_history_report ON approval_history(expense_report_id);

CREATE TABLE payments (
    id                  BIGSERIAL PRIMARY KEY,
    expense_report_id   BIGINT NOT NULL UNIQUE REFERENCES expense_reports(id),
    amount_cents         BIGINT NOT NULL,
    currency             VARCHAR(3) NOT NULL DEFAULT 'EGP',
    payment_method       VARCHAR(50) NOT NULL DEFAULT 'BANK_TRANSFER',
    payment_reference     VARCHAR(100),
    paid_at              TIMESTAMP,
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE accounting_entries (
    id                  BIGSERIAL PRIMARY KEY,
    expense_report_id   BIGINT NOT NULL REFERENCES expense_reports(id),
    payment_id          BIGINT REFERENCES payments(id),
    account_code        VARCHAR(50) NOT NULL,
    debit_cents          BIGINT NOT NULL DEFAULT 0,
    credit_cents          BIGINT NOT NULL DEFAULT 0,
    entry_date           DATE NOT NULL,
    description          VARCHAR(500),
    created_at          TIMESTAMP NOT NULL DEFAULT now(),
    created_by          VARCHAR(100),
    updated_at          TIMESTAMP NOT NULL DEFAULT now(),
    updated_by          VARCHAR(100),
    status              VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    version             BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX idx_accounting_entries_report ON accounting_entries(expense_report_id);

-- refresh tokens for JWT refresh flow
CREATE TABLE refresh_tokens (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash      VARCHAR(255) NOT NULL UNIQUE,
    expires_at      TIMESTAMP NOT NULL,
    revoked         BOOLEAN NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens(user_id);
