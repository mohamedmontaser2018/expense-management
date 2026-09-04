package com.expensemgmt.dto;

import java.time.Instant;

public record ReceiptDto(Long id, Long expenseLineId, String fileName, String contentType, Long fileSizeBytes, Instant uploadedAt) {
}
