package com.expensemgmt.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record SpendingPolicyRequest(
        @NotNull Long categoryId,
        Long roleId,
        @NotNull String period,
        @NotNull @Positive Long limitAmountCents,
        String currency,
        LocalDate effectiveFrom,
        LocalDate effectiveTo
) {
}
