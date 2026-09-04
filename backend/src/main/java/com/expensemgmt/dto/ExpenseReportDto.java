package com.expensemgmt.dto;

import java.time.Instant;
import java.util.List;

public record ExpenseReportDto(
        Long id,
        Long userId,
        String userFullName,
        String title,
        String currency,
        Long totalAmountCents,
        boolean hasPolicyViolation,
        String status,
        Instant submittedAt,
        Instant managerDecidedAt,
        Instant financeDecidedAt,
        Instant paidAt,
        List<ExpenseLineDto> lines
) {
}
