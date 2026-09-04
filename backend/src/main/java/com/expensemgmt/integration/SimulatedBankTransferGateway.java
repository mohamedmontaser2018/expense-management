package com.expensemgmt.integration;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SimulatedBankTransferGateway implements PaymentGatewayClient {

    @Override
    public PaymentExecutionResult execute(Long expenseReportId, long amountCents, String currency) {
        if (amountCents <= 0) {
            return new PaymentExecutionResult(false, null, "Amount must be positive");
        }
        String reference = "TXN-" + expenseReportId + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new PaymentExecutionResult(true, reference, "Executed " + amountCents + " " + currency + " transfer");
    }
}
