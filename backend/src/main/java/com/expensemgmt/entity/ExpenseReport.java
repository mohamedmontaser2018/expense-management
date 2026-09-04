package com.expensemgmt.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "expense_reports")
public class ExpenseReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    /** Sum of all lines, integer cents, atomically recalculated on every DRAFT mutation. */
    @Column(name = "total_amount_cents", nullable = false)
    private Long totalAmountCents = 0L;

    @Column(name = "has_policy_violation", nullable = false)
    private boolean hasPolicyViolation = false;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "manager_decided_at")
    private Instant managerDecidedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_decided_by")
    private User managerDecidedBy;

    @Column(name = "finance_decided_at")
    private Instant financeDecidedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "finance_decided_by")
    private User financeDecidedBy;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExpenseReportStatus status = ExpenseReportStatus.DRAFT;

    @OneToMany(mappedBy = "expenseReport", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<ExpenseLine> lines = new ArrayList<>();
}
