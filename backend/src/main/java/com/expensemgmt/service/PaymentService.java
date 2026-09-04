package com.expensemgmt.service;

import com.expensemgmt.entity.AccountingEntry;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.Payment;
import com.expensemgmt.entity.PaymentStatus;
import com.expensemgmt.entity.User;
import com.expensemgmt.exception.ConflictException;
import com.expensemgmt.integration.PaymentGatewayClient;
import com.expensemgmt.repository.AccountingEntryRepository;
import com.expensemgmt.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Executes the payment step and posts the corresponding accounting entries.
 * Called only after {@link ExpenseReportService#pay} has atomically flipped
 * the report to PAID, so double-payment is already ruled out by that guarded
 * transition.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final AccountingEntryRepository accountingEntryRepository;
    private final PaymentGatewayClient paymentGatewayClient;

    public PaymentService(PaymentRepository paymentRepository,
                           AccountingEntryRepository accountingEntryRepository,
                           PaymentGatewayClient paymentGatewayClient) {
        this.paymentRepository = paymentRepository;
        this.accountingEntryRepository = accountingEntryRepository;
        this.paymentGatewayClient = paymentGatewayClient;
    }

    @Transactional
    public Payment executeAndPost(ExpenseReport report, User actor) {
        if (paymentRepository.findByExpenseReportId(report.getId()).isPresent()) {
            throw new ConflictException("Expense report %d already has a payment recorded".formatted(report.getId()));
        }

        PaymentGatewayClient.PaymentExecutionResult result =
                paymentGatewayClient.execute(report.getId(), report.getTotalAmountCents(), report.getCurrency());

        Payment payment = new Payment();
        payment.setExpenseReport(report);
        payment.setAmountCents(report.getTotalAmountCents());
        payment.setCurrency(report.getCurrency());
        payment.setPaymentMethod("BANK_TRANSFER");
        payment.setPaymentReference(result.reference());
        payment.setPaidAt(Instant.now());
        payment.setStatus(result.success() ? PaymentStatus.COMPLETED : PaymentStatus.FAILED);
        Payment saved = paymentRepository.save(payment);

        postAccountingEntries(report, saved);
        return saved;
    }

    private void postAccountingEntries(ExpenseReport report, Payment payment) {
        LocalDate today = LocalDate.now();

        AccountingEntry debit = new AccountingEntry();
        debit.setExpenseReport(report);
        debit.setPayment(payment);
        debit.setAccountCode("6000-TRAVEL-EXPENSE");
        debit.setDebitCents(report.getTotalAmountCents());
        debit.setCreditCents(0L);
        debit.setEntryDate(today);
        debit.setDescription("Expense report #" + report.getId() + " - " + report.getTitle());
        accountingEntryRepository.save(debit);

        AccountingEntry credit = new AccountingEntry();
        credit.setExpenseReport(report);
        credit.setPayment(payment);
        credit.setAccountCode("1000-CASH");
        credit.setDebitCents(0L);
        credit.setCreditCents(report.getTotalAmountCents());
        credit.setEntryDate(today);
        credit.setDescription("Payment for expense report #" + report.getId());
        accountingEntryRepository.save(credit);
    }
}
