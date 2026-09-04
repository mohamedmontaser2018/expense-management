package com.expensemgmt.dto;

import java.time.LocalDate;

public record AccountingEntryDto(Long id, Long expenseReportId, String accountCode, Long debitCents,
                                  Long creditCents, LocalDate entryDate, String description) {
}
