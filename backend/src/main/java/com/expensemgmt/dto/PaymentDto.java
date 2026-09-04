package com.expensemgmt.dto;

import java.time.Instant;

public record PaymentDto(Long id, Long expenseReportId, Long amountCents, String currency, String paymentMethod,
                          String paymentReference, String status, Instant paidAt) {
}
