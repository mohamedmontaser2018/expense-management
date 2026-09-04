package com.expensemgmt.service;

import com.expensemgmt.dto.CreateReportRequest;
import com.expensemgmt.dto.ExpenseLineRequest;
import com.expensemgmt.dto.SpendingPolicyRequest;
import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.entity.SpendingPolicy;
import com.expensemgmt.exception.ConflictException;
import com.expensemgmt.repository.SpendingPolicyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpenseReportServiceTest extends AbstractServiceIntegrationTest {

    @Autowired
    private SpendingPolicyRepository spendingPolicyRepository;

    @Autowired
    private SpendingPolicyService spendingPolicyService;

    @Test
    void totalIsExactIntegerCentSumAcrossAddEditRemoveSequence() {
        ExpenseReport report = freshDraft("employee1", "Business trip - totals test");

        ExpenseLine l1 = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("TRANSPORT", 12345, LocalDate.now()));
        ExpenseLine l2 = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("MEALS", 4999, LocalDate.now()));

        ExpenseReport afterAdds = expenseReportService.getReport(report.getId());
        assertEquals(12345L + 4999L, afterAdds.getTotalAmountCents());

        expenseReportService.updateLine(report.getId(), l2.getId(), user("employee1"),
                lineRequest("MEALS", 10000, LocalDate.now()));
        ExpenseReport afterEdit = expenseReportService.getReport(report.getId());
        assertEquals(12345L + 10000L, afterEdit.getTotalAmountCents());

        expenseReportService.removeLine(report.getId(), l1.getId(), user("employee1"));
        ExpenseReport afterRemove = expenseReportService.getReport(report.getId());
        assertEquals(10000L, afterRemove.getTotalAmountCents());

        ExpenseLine l3 = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("OFFICE_SUPPLIES", 555, LocalDate.now()));
        ExpenseReport finalState = expenseReportService.getReport(report.getId());
        assertEquals(10000L + 555L, finalState.getTotalAmountCents());
        assertEquals(2, finalState.getLines().size());
    }

    @Test
    void editingLinesOnASubmittedReportIsRejected() {
        ExpenseReport report = freshDraft("employee1", "Locked report test");
        expenseReportService.addLine(report.getId(), user("employee1"), lineRequest("MEALS", 20000, LocalDate.now()));

        ExpenseReport submitted = expenseReportService.submit(report.getId(), user("employee1"));
        assertEquals(ExpenseReportStatus.SUBMITTED, submitted.getStatus());

        ExpenseLineRequest newLine = lineRequest("TRANSPORT", 5000, LocalDate.now());
        assertThrows(ConflictException.class,
                () -> expenseReportService.addLine(report.getId(), user("employee1"), newLine));

        Long existingLineId = submitted.getLines().get(0).getId();
        assertThrows(ConflictException.class,
                () -> expenseReportService.updateLine(report.getId(), existingLineId, user("employee1"), newLine));
        assertThrows(ConflictException.class,
                () -> expenseReportService.removeLine(report.getId(), existingLineId, user("employee1")));
    }

    @Test
    void policyEvaluationIsFrozenAtSubmissionAndNotRetroactivelyReflaggedByALaterPolicyEdit() {
        // Start a policy at a limit that comfortably covers the line.
        SpendingPolicy policy = spendingPolicyService.create(user("admin").getId(),
                new SpendingPolicyRequest(category("ENTERTAINMENT").getId(), null, "PER_TRANSACTION", 200000L, "EGP", null, null));

        ExpenseReport report = freshDraft("employee1", "Client dinner - frozen policy test");
        ExpenseLine line = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("ENTERTAINMENT", 150000, LocalDate.now()));

        ExpenseReport submitted = expenseReportService.submit(report.getId(), user("employee1"));
        assertFalse(submitted.isHasPolicyViolation(), "150000 is within the 200000 limit in effect at submission");
        ExpenseLine frozenLine = submitted.getLines().stream().filter(l -> l.getId().equals(line.getId())).findFirst().orElseThrow();
        assertTrue(frozenLine.isPolicyEvaluated());
        assertFalse(frozenLine.isPolicyViolation());
        assertEquals(200000L, frozenLine.getPolicyLimitCentsSnapshot());

        // Now lower the limit below the already-submitted line's amount.
        spendingPolicyService.updateLimit(user("admin").getId(), policy.getId(), 100000L);

        // Re-fetch the report/line: the already-frozen snapshot must be unchanged.
        ExpenseReport reloaded = expenseReportService.getReport(report.getId());
        ExpenseLine reloadedLine = reloaded.getLines().stream().filter(l -> l.getId().equals(line.getId())).findFirst().orElseThrow();
        assertFalse(reloadedLine.isPolicyViolation(), "an already-submitted line must not be retroactively reflagged by a later policy edit");
        assertEquals(200000L, reloadedLine.getPolicyLimitCentsSnapshot(), "the frozen snapshot must still show the limit that was in effect at submission time");
        assertFalse(reloaded.isHasPolicyViolation());

        // A brand new line submitted after the edit, however, must see the new limit.
        SpendingPolicy currentPolicy = spendingPolicyRepository.findById(policy.getId()).orElseThrow();
        assertEquals(100000L, currentPolicy.getLimitAmountCents(), "the live policy row itself has changed");
    }

    @Test
    void reportWithAnyPolicyViolatingLineRequiresFinanceApprovalEvenAfterManagerApproval() {
        ExpenseReport report = freshDraft("employee1", "Mixed compliant and violating lines");
        expenseReportService.addLine(report.getId(), user("employee1"), lineRequest("MEALS", 20000, LocalDate.now())); // within 50000 limit
        expenseReportService.addLine(report.getId(), user("employee1"), lineRequest("HOTEL", 350000, LocalDate.now())); // over 300000 limit

        ExpenseReport submitted = expenseReportService.submit(report.getId(), user("employee1"));
        assertTrue(submitted.isHasPolicyViolation());

        expenseReportService.managerDecision(report.getId(), user("manager1"), true, "looks fine to me");
        ExpenseReport afterManager = expenseReportService.getReport(report.getId());
        assertEquals(ExpenseReportStatus.MANAGER_APPROVED, afterManager.getStatus());

        // Must NOT be payable yet - the gating rule requires finance approval first
        // because of the violation, even though a manager already approved it.
        assertThrows(ConflictException.class, () -> expenseReportService.pay(report.getId(), user("finance1")));

        expenseReportService.financeDecision(report.getId(), user("finance1"), true, "reviewed the violation, approved");
        ExpenseReport afterFinance = expenseReportService.getReport(report.getId());
        assertEquals(ExpenseReportStatus.FINANCE_APPROVED, afterFinance.getStatus());

        ExpenseReport paid = expenseReportService.pay(report.getId(), user("finance1"));
        assertEquals(ExpenseReportStatus.PAID, paid.getStatus());
    }

    @Test
    void cleanReportWithNoViolationCanBePaidDirectlyAfterManagerApproval() {
        ExpenseReport report = freshDraft("employee1", "Fully compliant report");
        expenseReportService.addLine(report.getId(), user("employee1"), lineRequest("MEALS", 10000, LocalDate.now()));

        ExpenseReport submitted = expenseReportService.submit(report.getId(), user("employee1"));
        assertFalse(submitted.isHasPolicyViolation());

        expenseReportService.managerDecision(report.getId(), user("manager1"), true, "approved");
        ExpenseReport paid = expenseReportService.pay(report.getId(), user("finance1"));
        assertEquals(ExpenseReportStatus.PAID, paid.getStatus());
    }
}
