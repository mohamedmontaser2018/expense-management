package com.expensemgmt.integration;

/**
 * Abstraction over the external payment rail used to execute a reimbursement.
 * {@link SimulatedBankTransferGateway} is the only implementation wired in this
 * portfolio project (no real bank credentials exist here) - it deterministically
 * produces a reference the same way a real gateway integration would be called
 * from {@code PaymentService}, so swapping in a real provider later only means
 * adding a second implementation of this interface.
 */
public interface PaymentGatewayClient {
    PaymentExecutionResult execute(Long expenseReportId, long amountCents, String currency);

    record PaymentExecutionResult(boolean success, String reference, String message) {
    }
}
