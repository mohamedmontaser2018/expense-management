package com.expensemgmt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "expense_lines")
public class ExpenseLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense_report_id", nullable = false)
    private ExpenseReport expenseReport;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private ExpenseCategory category;

    @Column(length = 500)
    private String description;

    @Column(name = "amount_cents", nullable = false)
    private Long amountCents;

    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    // ---- Frozen policy-evaluation snapshot, captured at submission time. ----
    // These fields are set exactly once, when the parent report is submitted,
    // and are never recomputed against the live spending_policies table again -
    // that is what keeps a later policy edit from retroactively re-flagging an
    // already-submitted line.
    @Column(name = "policy_evaluated", nullable = false)
    private boolean policyEvaluated = false;

    @Column(name = "policy_violation", nullable = false)
    private boolean policyViolation = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicable_policy_id")
    private SpendingPolicy applicablePolicy;

    @Column(name = "policy_limit_cents_snapshot")
    private Long policyLimitCentsSnapshot;

    @Column(name = "policy_evaluated_at")
    private Instant policyEvaluatedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordStatus status = RecordStatus.ACTIVE;
}
