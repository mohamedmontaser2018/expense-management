package com.expensemgmt.specification;

import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.ZoneOffset;

public final class ExpenseReportSpecifications {

    private ExpenseReportSpecifications() {
    }

    public static Specification<ExpenseReport> forUser(Long userId) {
        return (root, query, cb) -> userId == null ? null : cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<ExpenseReport> withStatus(ExpenseReportStatus status) {
        return (root, query, cb) -> status == null ? null : cb.equal(root.get("status"), status);
    }

    public static Specification<ExpenseReport> submittedFrom(LocalDate from) {
        return (root, query, cb) -> from == null ? null
                : cb.greaterThanOrEqualTo(root.get("submittedAt"), from.atStartOfDay().toInstant(ZoneOffset.UTC));
    }

    public static Specification<ExpenseReport> submittedTo(LocalDate to) {
        return (root, query, cb) -> to == null ? null
                : cb.lessThanOrEqualTo(root.get("submittedAt"), to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
    }

    public static Specification<ExpenseReport> hasViolation(Boolean violation) {
        return (root, query, cb) -> violation == null ? null : cb.equal(root.get("hasPolicyViolation"), violation);
    }
}
