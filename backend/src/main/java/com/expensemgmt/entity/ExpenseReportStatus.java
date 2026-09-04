package com.expensemgmt.entity;

/**
 * DRAFT -> SUBMITTED -> MANAGER_APPROVED | MANAGER_REJECTED
 *                    -> FINANCE_APPROVED | FINANCE_REJECTED -> PAID
 *
 * A report with any policy-violating line must pass through FINANCE_APPROVED
 * before it can be PAID even if a manager already approved it - manager approval
 * alone is never sufficient for a violating report.
 */
public enum ExpenseReportStatus {
    DRAFT,
    SUBMITTED,
    MANAGER_APPROVED,
    MANAGER_REJECTED,
    FINANCE_APPROVED,
    FINANCE_REJECTED,
    PAID
}
