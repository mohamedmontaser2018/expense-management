package com.expensemgmt.dto;

import java.time.LocalDate;

public record SpendingPolicyDto(
        Long id,
        Long categoryId,
        String categoryCode,
        Long roleId,
        String roleName,
        String period,
        Long limitAmountCents,
        String currency,
        LocalDate effectiveFrom,
        LocalDate effectiveTo
) {
}
