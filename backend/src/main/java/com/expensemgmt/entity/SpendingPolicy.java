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

import java.time.LocalDate;

/**
 * Data-driven spending limit lookup key: category (+ optional role for a
 * role-scoped override). Never hardcode limits per-category in Java - all
 * limits live here and are resolved at evaluation time by
 * {@code PolicyEvaluationService}.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "spending_policies")
public class SpendingPolicy extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private ExpenseCategory category;

    /** Null = applies to every role unless a more specific role-scoped policy exists. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id")
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PolicyPeriod period;

    @Column(name = "limit_amount_cents", nullable = false)
    private Long limitAmountCents;

    @Column(nullable = false, length = 3)
    private String currency = "EGP";

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom = LocalDate.now();

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecordStatus status = RecordStatus.ACTIVE;
}
