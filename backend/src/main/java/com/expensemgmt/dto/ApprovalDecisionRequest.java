package com.expensemgmt.dto;

import jakarta.validation.constraints.NotNull;

public record ApprovalDecisionRequest(@NotNull Boolean approve, String comment) {
}
