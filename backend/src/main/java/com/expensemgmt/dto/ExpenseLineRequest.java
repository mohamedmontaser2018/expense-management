package com.expensemgmt.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record ExpenseLineRequest(
        @NotNull Long categoryId,
        String description,
        @NotNull @Positive Long amountCents,
        String currency,
        @NotNull LocalDate expenseDate
) {
}
