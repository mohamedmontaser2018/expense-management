package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.exception.ConflictException;
import com.expensemgmt.repository.ApprovalHistoryRepository;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two managers racing to decide the same SUBMITTED report. The guarded
 * UPDATE ... WHERE status = 'SUBMITTED' in
 * ExpenseReportRepository#tryManagerDecision means the database itself
 * arbitrates the race: exactly one UPDATE affects a row, the other affects
 * zero and the service turns that into a clean ConflictException - never a
 * duplicate approval_history row and never a corrupted status.
 */
class ExpenseReportConcurrencyTest extends AbstractServiceIntegrationTest {

    @Autowired
    private ApprovalHistoryRepository approvalHistoryRepository;

    @RepeatedTest(5)
    void exactlyOneOfTwoConcurrentManagerDecisionsApplies() throws Exception {
        ExpenseReport report = freshDraft("employee1", "Concurrency race test");
        expenseReportService.addLine(report.getId(), user("employee1"), lineRequest("MEALS", 15000, LocalDate.now()));
        expenseReportService.submit(report.getId(), user("employee1"));

        Long reportId = report.getId();
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();

        Runnable managerApprove = () -> {
            try {
                startLatch.await();
                expenseReportService.managerDecision(reportId, user("manager1"), true, "manager1 approves");
                successCount.incrementAndGet();
            } catch (ConflictException e) {
                conflictCount.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
        Runnable managerReject = () -> {
            try {
                startLatch.await();
                expenseReportService.managerDecision(reportId, user("manager2"), false, "manager2 rejects");
                successCount.incrementAndGet();
            } catch (ConflictException e) {
                conflictCount.incrementAndGet();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };

        Future<?> f1 = pool.submit(managerApprove);
        Future<?> f2 = pool.submit(managerReject);
        startLatch.countDown();
        f1.get(10, TimeUnit.SECONDS);
        f2.get(10, TimeUnit.SECONDS);
        pool.shutdown();

        assertEquals(1, successCount.get(), "exactly one concurrent decision must apply");
        assertEquals(1, conflictCount.get(), "the loser must get a clean conflict, not a crash or a second success");

        ExpenseReport finalState = expenseReportService.getReport(reportId);
        assertTrue(finalState.getStatus() == ExpenseReportStatus.MANAGER_APPROVED
                || finalState.getStatus() == ExpenseReportStatus.MANAGER_REJECTED);

        List<?> history = approvalHistoryRepository.findByExpenseReportIdOrderByIdAsc(reportId);
        assertEquals(1, history.size(), "no duplicate approval_history row must be created for the loser");
    }
}
