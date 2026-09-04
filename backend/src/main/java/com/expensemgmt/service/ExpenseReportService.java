package com.expensemgmt.service;

import com.expensemgmt.audit.AuditLogService;
import com.expensemgmt.dto.CreateReportRequest;
import com.expensemgmt.dto.ExpenseLineRequest;
import com.expensemgmt.entity.ApprovalAction;
import com.expensemgmt.entity.ApprovalHistory;
import com.expensemgmt.entity.ApprovalStage;
import com.expensemgmt.entity.ExpenseCategory;
import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.entity.User;
import com.expensemgmt.exception.ConflictException;
import com.expensemgmt.exception.ForbiddenException;
import com.expensemgmt.exception.ResourceNotFoundException;
import com.expensemgmt.notification.NotificationService;
import com.expensemgmt.repository.ApprovalHistoryRepository;
import com.expensemgmt.repository.ExpenseCategoryRepository;
import com.expensemgmt.repository.ExpenseLineRepository;
import com.expensemgmt.repository.ExpenseReportRepository;
import com.expensemgmt.service.PolicyEvaluationService.PolicyEvaluationResult;
import com.expensemgmt.validation.ExpenseReportValidationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The approval-workflow centerpiece. Two correctness properties are enforced here:
 * <ol>
 *   <li>{@code total_amount_cents} is always the exact integer-cent sum of a
 *       DRAFT report's lines, recalculated atomically inside the same
 *       transaction as every line add/edit/remove, and the report is locked
 *       (no line mutation accepted) the instant it leaves DRAFT.</li>
 *   <li>Manager/finance decisions use a guarded UPDATE ... WHERE status = X so
 *       exactly one of two concurrent decisions on the same report can ever
 *       apply; the loser gets a clean 409 Conflict, never a duplicate
 *       approval_history row.</li>
 * </ol>
 */
@Service
public class ExpenseReportService {

    private final ExpenseReportRepository expenseReportRepository;
    private final ExpenseLineRepository expenseLineRepository;
    private final ExpenseCategoryRepository expenseCategoryRepository;
    private final ApprovalHistoryRepository approvalHistoryRepository;
    private final ExpenseReportValidationService validationService;
    private final PolicyEvaluationService policyEvaluationService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ExpenseReportService(ExpenseReportRepository expenseReportRepository,
                                 ExpenseLineRepository expenseLineRepository,
                                 ExpenseCategoryRepository expenseCategoryRepository,
                                 ApprovalHistoryRepository approvalHistoryRepository,
                                 ExpenseReportValidationService validationService,
                                 PolicyEvaluationService policyEvaluationService,
                                 AuditLogService auditLogService,
                                 NotificationService notificationService) {
        this.expenseReportRepository = expenseReportRepository;
        this.expenseLineRepository = expenseLineRepository;
        this.expenseCategoryRepository = expenseCategoryRepository;
        this.approvalHistoryRepository = approvalHistoryRepository;
        this.validationService = validationService;
        this.policyEvaluationService = policyEvaluationService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    @Transactional
    public ExpenseReport createReport(User owner, CreateReportRequest request) {
        ExpenseReport report = new ExpenseReport();
        report.setUser(owner);
        report.setTitle(request.title());
        report.setCurrency(request.currency() != null ? request.currency() : "EGP");
        report.setStatus(ExpenseReportStatus.DRAFT);
        report.setTotalAmountCents(0L);
        ExpenseReport saved = expenseReportRepository.save(report);
        auditLogService.record(owner.getId(), "ExpenseReport", saved.getId(), "CREATE", null, "DRAFT");
        return saved;
    }

    @Transactional
    public ExpenseReport getOwnedReport(Long reportId, User owner) {
        ExpenseReport report = expenseReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense report %d not found".formatted(reportId)));
        if (!report.getUser().getId().equals(owner.getId())) {
            throw new ForbiddenException("You do not own expense report %d".formatted(reportId));
        }
        return report;
    }

    @Transactional
    public ExpenseReport getReport(Long reportId) {
        return expenseReportRepository.findByIdFetchLines(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense report %d not found".formatted(reportId)));
    }

    @Transactional
    public java.util.List<ExpenseReport> search(org.springframework.data.jpa.domain.Specification<ExpenseReport> spec) {
        return expenseReportRepository.findAll(spec);
    }

    @Transactional
    public ExpenseLine addLine(Long reportId, User owner, ExpenseLineRequest request) {
        ExpenseReport report = getOwnedReport(reportId, owner);
        validationService.assertEditable(report);

        ExpenseCategory category = expenseCategoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category %d not found".formatted(request.categoryId())));

        ExpenseLine line = new ExpenseLine();
        line.setExpenseReport(report);
        line.setCategory(category);
        line.setDescription(request.description());
        line.setAmountCents(request.amountCents());
        line.setCurrency(request.currency() != null ? request.currency() : report.getCurrency());
        line.setExpenseDate(request.expenseDate());
        ExpenseLine saved = expenseLineRepository.save(line);

        recalcTotal(report);
        auditLogService.record(owner.getId(), "ExpenseLine", saved.getId(), "CREATE", null,
                "amountCents=" + saved.getAmountCents());
        return saved;
    }

    @Transactional
    public ExpenseLine updateLine(Long reportId, Long lineId, User owner, ExpenseLineRequest request) {
        ExpenseReport report = getOwnedReport(reportId, owner);
        validationService.assertEditable(report);

        ExpenseLine line = expenseLineRepository.findById(lineId)
                .filter(l -> l.getExpenseReport().getId().equals(reportId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense line %d not found on report %d".formatted(lineId, reportId)));

        String oldValue = "amountCents=" + line.getAmountCents();

        ExpenseCategory category = expenseCategoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category %d not found".formatted(request.categoryId())));

        line.setCategory(category);
        line.setDescription(request.description());
        line.setAmountCents(request.amountCents());
        line.setCurrency(request.currency() != null ? request.currency() : report.getCurrency());
        line.setExpenseDate(request.expenseDate());
        ExpenseLine saved = expenseLineRepository.save(line);

        recalcTotal(report);
        auditLogService.record(owner.getId(), "ExpenseLine", saved.getId(), "UPDATE", oldValue,
                "amountCents=" + saved.getAmountCents());
        return saved;
    }

    @Transactional
    public void removeLine(Long reportId, Long lineId, User owner) {
        ExpenseReport report = getOwnedReport(reportId, owner);
        validationService.assertEditable(report);

        ExpenseLine line = expenseLineRepository.findById(lineId)
                .filter(l -> l.getExpenseReport().getId().equals(reportId))
                .orElseThrow(() -> new ResourceNotFoundException("Expense line %d not found on report %d".formatted(lineId, reportId)));

        expenseLineRepository.delete(line);
        recalcTotal(report);
        auditLogService.record(owner.getId(), "ExpenseLine", lineId, "DELETE", "amountCents=" + line.getAmountCents(), null);
    }

    /** Atomic, DRAFT-only total recalculation: exact integer-cent sum of the report's lines. */
    private void recalcTotal(ExpenseReport report) {
        long sum = expenseLineRepository.sumAmountCentsByReportId(report.getId());
        report.setTotalAmountCents(sum);
        expenseReportRepository.save(report);
    }

    /**
     * DRAFT -> SUBMITTED. Evaluates and freezes the spending-policy outcome for
     * every line exactly once, here. Nothing downstream ever re-evaluates a
     * line's policy_violation flag against the live spending_policies table.
     */
    @Transactional
    public ExpenseReport submit(Long reportId, User owner) {
        ExpenseReport report = getOwnedReport(reportId, owner);
        validationService.assertSubmittable(report);

        boolean anyViolation = false;
        for (ExpenseLine line : report.getLines()) {
            PolicyEvaluationResult result = policyEvaluationService.evaluate(line, owner);
            line.setPolicyEvaluated(result.evaluated());
            line.setPolicyViolation(result.violation());
            line.setApplicablePolicy(result.matchedPolicy());
            line.setPolicyLimitCentsSnapshot(result.limitCents());
            line.setPolicyEvaluatedAt(result.evaluatedAt());
            expenseLineRepository.save(line);
            anyViolation = anyViolation || result.violation();
        }

        report.setHasPolicyViolation(anyViolation);
        report.setStatus(ExpenseReportStatus.SUBMITTED);
        report.setSubmittedAt(Instant.now());
        ExpenseReport saved = expenseReportRepository.save(report);

        auditLogService.record(owner.getId(), "ExpenseReport", saved.getId(), "SUBMIT", "DRAFT",
                "SUBMITTED,hasPolicyViolation=" + anyViolation);
        notificationService.notifyManagerApprovalNeeded(saved.getId(), null);
        return saved;
    }

    /** SUBMITTED -> MANAGER_APPROVED | MANAGER_REJECTED, guarded against concurrent double-decision. */
    @Transactional
    public void managerDecision(Long reportId, User manager, boolean approve, String comment) {
        ExpenseReportStatus newStatus = approve ? ExpenseReportStatus.MANAGER_APPROVED : ExpenseReportStatus.MANAGER_REJECTED;
        int updated = expenseReportRepository.tryManagerDecision(
                reportId, ExpenseReportStatus.SUBMITTED, newStatus, manager, manager.getUsername(), Instant.now());

        if (updated == 0) {
            throw new ConflictException(
                    "Expense report %d was already processed at the manager stage (or does not exist / is not SUBMITTED)"
                            .formatted(reportId));
        }

        ExpenseReport report = getReport(reportId);
        recordApprovalHistory(report, ApprovalStage.MANAGER, manager, approve, comment);
        notificationService.notifyEmployeeDecision(reportId, report.getUser().getId(), "MANAGER", approve);
        if (approve && report.isHasPolicyViolation()) {
            notificationService.notifyFinanceApprovalNeeded(reportId);
        }
    }

    /** MANAGER_APPROVED -> FINANCE_APPROVED | FINANCE_REJECTED, guarded against concurrent double-decision. */
    @Transactional
    public void financeDecision(Long reportId, User finance, boolean approve, String comment) {
        ExpenseReportStatus newStatus = approve ? ExpenseReportStatus.FINANCE_APPROVED : ExpenseReportStatus.FINANCE_REJECTED;
        int updated = expenseReportRepository.tryFinanceDecision(
                reportId, ExpenseReportStatus.MANAGER_APPROVED, newStatus, finance, finance.getUsername(), Instant.now());

        if (updated == 0) {
            throw new ConflictException(
                    "Expense report %d was already processed at the finance stage (or does not exist / is not MANAGER_APPROVED)"
                            .formatted(reportId));
        }

        ExpenseReport report = getReport(reportId);
        recordApprovalHistory(report, ApprovalStage.FINANCE, finance, approve, comment);
        notificationService.notifyEmployeeDecision(reportId, report.getUser().getId(), "FINANCE", approve);
    }

    /**
     * Pays a report. A clean report may be paid straight from MANAGER_APPROVED;
     * a report with any policy-violating line must first reach FINANCE_APPROVED
     * - this is enforced atomically by the guarded UPDATE, and this method
     * translates a 0-row result into a precise error rather than a generic one.
     */
    @Transactional
    public ExpenseReport pay(Long reportId, User actor) {
        int updated = expenseReportRepository.tryMarkPaid(reportId, actor.getUsername(), Instant.now());
        if (updated == 0) {
            ExpenseReport report = getReport(reportId);
            if (report.getStatus() == ExpenseReportStatus.MANAGER_APPROVED && report.isHasPolicyViolation()) {
                throw new ConflictException(
                        "Expense report %d has a policy violation and requires FINANCE approval before it can be paid"
                                .formatted(reportId));
            }
            throw new ConflictException(
                    "Expense report %d is %s and is not in a payable state".formatted(reportId, report.getStatus()));
        }
        ExpenseReport report = getReport(reportId);
        auditLogService.record(actor.getId(), "ExpenseReport", reportId, "PAY", null, "PAID");
        notificationService.notifyPaymentCompleted(reportId, report.getUser().getId(), null);
        return report;
    }

    private void recordApprovalHistory(ExpenseReport report, ApprovalStage stage, User actor, boolean approve, String comment) {
        ApprovalHistory history = new ApprovalHistory();
        history.setExpenseReport(report);
        history.setStage(stage);
        history.setAction(approve ? ApprovalAction.APPROVED : ApprovalAction.REJECTED);
        history.setActor(actor);
        history.setComment(comment);
        approvalHistoryRepository.save(history);
        auditLogService.record(actor.getId(), "ExpenseReport", report.getId(),
                stage + "_" + (approve ? "APPROVED" : "REJECTED"), null, comment);
    }
}
