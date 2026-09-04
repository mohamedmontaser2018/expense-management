package com.expensemgmt.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateReportRequest(@NotBlank String title, String currency) {
}
