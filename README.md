# Expense Management

An employee expense report system with a data-driven spending-policy engine and a
two-stage manager → finance approval workflow, built around a guarded database
transition that makes concurrent approval decisions race-safe by construction.

Stack: **Spring Boot 4 / Java 22** (backend) · **Next.js / TypeScript / Tailwind**
(web back-office) · **Flutter / Dart / Riverpod** (mobile — submit expenses and
attach receipt photos on the go) · **PostgreSQL** · **Flyway** · **JWT auth + RBAC**.

## The centerpiece: a guarded workflow that cannot lose a race, and a policy
## engine with zero per-category branching

### 1. Manager/finance decisions — guarded UPDATE, not read-check-write

`ExpenseReportService#managerDecision` and `#financeDecision` never do a plain
"load the report, check its status in Java, then save." Each decision is a single
guarded SQL statement:

```sql
UPDATE expense_reports
   SET status = :newStatus, manager_decided_by = :actor, manager_decided_at = :now
 WHERE id = :reportId AND status = 'SUBMITTED'
```

Postgres's own row lock arbitrates a race between two managers deciding the same
report at once: exactly one `UPDATE` affects a row, the other affects zero, and
the service turns that zero-row result into a clean `ConflictException` — never a
duplicate `approval_history` row, never a corrupted status. Proven by
`ExpenseReportConcurrencyTest` (repeated 5×): of two concurrent decisions on the
same `SUBMITTED` report, exactly one succeeds, exactly one gets a conflict, and
the report ends in exactly one final state with exactly one approval-history row.

Payment is gated the same way: a clean report can be paid straight from
`MANAGER_APPROVED`, but any report with a policy-violating line must first reach
`FINANCE_APPROVED` — enforced atomically by `tryMarkPaid`'s guarded `UPDATE`, with
`ExpenseReportService#pay` translating a 0-row result into the precise reason
(needs finance approval vs. wrong status) rather than a generic error.

### 2. Spending-policy engine — fully data-driven, no per-category `if/else`

`PolicyEvaluationService` resolves the applicable `spending_policies` row for a
line's category (a role-specific override, e.g. a higher hotel limit for
`MANAGER`, takes precedence over the category-wide default) and compares the
line's amount against it. Adding a category or a stricter role override is a new
`spending_policies` row — never a code change. The outcome is evaluated **once**,
at submission (`ExpenseReportService#submit`), and frozen onto the line
(`policy_evaluated`, `policy_violation`, `policy_limit_cents_snapshot`); nothing
downstream ever re-evaluates a submitted line against the live policy table, so a
later policy change can't retroactively flip an already-submitted report's
violation flag.

## Workflow

```
DRAFT --(submit, policy evaluated & frozen)--> SUBMITTED
SUBMITTED --(manager)--> MANAGER_APPROVED | MANAGER_REJECTED
MANAGER_APPROVED --(finance, required if any line violates policy)--> FINANCE_APPROVED | FINANCE_REJECTED
MANAGER_APPROVED (clean) | FINANCE_APPROVED --(finance)--> PAID
```

Lines may only be added/edited/removed while a report is `DRAFT`; the report
(and its `total_amount_cents`, an exact integer-cent sum recalculated atomically
inside the same transaction as every line mutation) is locked the instant it
leaves `DRAFT`.

## Domain model

`users`/`roles`/`permissions`/`role_permissions` (RBAC: `ADMIN`, `EMPLOYEE`,
`MANAGER`, `FINANCE`), `expense_categories`, `spending_policies` (category +
optional role override, period, limit), `expense_reports`, `expense_lines`
(policy outcome frozen at submission), `receipts` (files attached to a line),
`approval_history` (one row per manager/finance decision), `payments`,
`accounting_entries`, `audit_logs`.

## Repository layout

```
backend/    Spring Boot 4 / Java 22 — config, security, controller, service, repository,
            entity, dto, mapper, validation, exception, specification, integration,
            reporting, audit, notification
frontend/   Next.js / TypeScript / Tailwind — back-office web app (login, reports list,
            report detail, policies)
mobile/     Flutter / Dart / Riverpod — submit reports, add lines, attach receipt photos,
            and (for managers/finance) review the approval queue on the go:
            core/{api,routing,theme,utils},
            features/{authentication,categories,reports,receipts}
```

## Running it

### Backend

```bash
# Postgres: create expense_management and expense_management_test databases/role first
cd backend
./gradlew bootRun          # http://localhost:8080, Swagger UI at /swagger-ui.html
./gradlew test             # real JUnit tests against expense_management_test (no mocks) — 18/18 passing
```

### Frontend

```bash
cd frontend
npm install
npm run dev                # http://localhost:3000
npm run build               # production build — verified clean
```

### Mobile

```bash
cd mobile
flutter pub get
flutter run --dart-define=API_BASE_URL=http://10.0.2.2:8080   # Android emulator -> host
flutter analyze             # no issues
flutter test                # 14/14 passing
```

Seed users (password `Password123!`): `admin`, `employee1`, `manager1`,
`manager2`, `finance1`.

## CI

GitHub Actions (`.github/workflows/ci.yml`) runs all three: backend build+test
against a real Postgres service container, frontend lint+build, mobile
analyze+test.
