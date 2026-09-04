package com.expensemgmt.dto;

import java.time.Instant;
import java.time.LocalDate;

public record ExpenseLineDto(
        Long id,
        Long categoryId,
        String categoryName,
        String description,
        Long amountCents,
        String currency,
        LocalDate expenseDate,
        boolean policyEvaluated,
        boolean policyViolation,
        Long policyLimitCentsSnapshot,
        Instant policyEvaluatedAt,
        int receiptCount
) {
}
