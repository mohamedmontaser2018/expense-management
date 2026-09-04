package com.expensemgmt.controller;

import com.expensemgmt.dto.ApprovalDecisionRequest;
import com.expensemgmt.dto.CreateReportRequest;
import com.expensemgmt.dto.ExpenseLineRequest;
import com.expensemgmt.dto.ExpenseReportDto;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.entity.User;
import com.expensemgmt.exception.ForbiddenException;
import com.expensemgmt.mapper.ExpenseReportMapper;
import com.expensemgmt.security.SecurityUtils;
import com.expensemgmt.service.ExpenseReportService;
import com.expensemgmt.service.PaymentService;
import com.expensemgmt.specification.ExpenseReportSpecifications;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Expense Reports")
@RestController
@RequestMapping("/api/reports")
public class ExpenseReportController {

    private final ExpenseReportService expenseReportService;
    private final PaymentService paymentService;
    private final ExpenseReportMapper expenseReportMapper;
    private final SecurityUtils securityUtils;

    public ExpenseReportController(ExpenseReportService expenseReportService,
                                    PaymentService paymentService,
                                    ExpenseReportMapper expenseReportMapper,
                                    SecurityUtils securityUtils) {
        this.expenseReportService = expenseReportService;
        this.paymentService = paymentService;
        this.expenseReportMapper = expenseReportMapper;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ResponseEntity<ExpenseReportDto> create(@Valid @RequestBody CreateReportRequest request) {
        User owner = securityUtils.currentUser();
        ExpenseReport report = expenseReportService.createReport(owner, request);
        return ResponseEntity.ok(expenseReportMapper.toDto(report));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExpenseReportDto> get(@PathVariable Long id) {
        User requester = securityUtils.currentUser();
        ExpenseReport report = expenseReportService.getReport(id);
        boolean isOwner = report.getUser().getId().equals(requester.getId());
        boolean isReviewer = requester.getRoles().stream()
                .anyMatch(r -> List.of("MANAGER", "FINANCE", "ADMIN").contains(r.getName()));
        if (!isOwner && !isReviewer) {
            throw new ForbiddenException("You cannot view expense report %d".formatted(id));
        }
        return ResponseEntity.ok(expenseReportMapper.toDto(report));
    }

    @GetMapping
    public ResponseEntity<List<ExpenseReportDto>> list(@RequestParam(required = false) String status,
                                                         @RequestParam(required = false) Boolean mineOnly) {
        User requester = securityUtils.currentUser();
        Specification<ExpenseReport> spec = (root, query, cb) -> null;
        if (Boolean.TRUE.equals(mineOnly)) {
            spec = spec.and(ExpenseReportSpecifications.forUser(requester.getId()));
        }
        if (status != null) {
            spec = spec.and(ExpenseReportSpecifications.withStatus(ExpenseReportStatus.valueOf(status)));
        }
        List<ExpenseReportDto> result = expenseReportService.search(spec).stream().map(expenseReportMapper::toDto).toList();
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/lines")
    public ResponseEntity<ExpenseReportDto> addLine(@PathVariable Long id, @Valid @RequestBody ExpenseLineRequest request) {
        User owner = securityUtils.currentUser();
        expenseReportService.addLine(id, owner, request);
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }

    @PutMapping("/{id}/lines/{lineId}")
    public ResponseEntity<ExpenseReportDto> updateLine(@PathVariable Long id, @PathVariable Long lineId,
                                                         @Valid @RequestBody ExpenseLineRequest request) {
        User owner = securityUtils.currentUser();
        expenseReportService.updateLine(id, lineId, owner, request);
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }

    @DeleteMapping("/{id}/lines/{lineId}")
    public ResponseEntity<ExpenseReportDto> removeLine(@PathVariable Long id, @PathVariable Long lineId) {
        User owner = securityUtils.currentUser();
        expenseReportService.removeLine(id, lineId, owner);
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ExpenseReportDto> submit(@PathVariable Long id) {
        User owner = securityUtils.currentUser();
        ExpenseReport report = expenseReportService.submit(id, owner);
        return ResponseEntity.ok(expenseReportMapper.toDto(report));
    }

    @PostMapping("/{id}/manager-decision")
    @PreAuthorize("hasRole('MANAGER')")
    public ResponseEntity<ExpenseReportDto> managerDecision(@PathVariable Long id, @Valid @RequestBody ApprovalDecisionRequest request) {
        User manager = securityUtils.currentUser();
        expenseReportService.managerDecision(id, manager, request.approve(), request.comment());
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }

    @PostMapping("/{id}/finance-decision")
    @PreAuthorize("hasRole('FINANCE')")
    public ResponseEntity<ExpenseReportDto> financeDecision(@PathVariable Long id, @Valid @RequestBody ApprovalDecisionRequest request) {
        User finance = securityUtils.currentUser();
        expenseReportService.financeDecision(id, finance, request.approve(), request.comment());
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }

    @PostMapping("/{id}/pay")
    @PreAuthorize("hasRole('FINANCE')")
    public ResponseEntity<ExpenseReportDto> pay(@PathVariable Long id) {
        User actor = securityUtils.currentUser();
        ExpenseReport report = expenseReportService.pay(id, actor);
        paymentService.executeAndPost(report, actor);
        return ResponseEntity.ok(expenseReportMapper.toDto(expenseReportService.getReport(id)));
    }
}
