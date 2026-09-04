package com.expensemgmt.service;

import com.expensemgmt.audit.AuditLogService;
import com.expensemgmt.dto.SpendingPolicyRequest;
import com.expensemgmt.entity.ExpenseCategory;
import com.expensemgmt.entity.PolicyPeriod;
import com.expensemgmt.entity.Role;
import com.expensemgmt.entity.SpendingPolicy;
import com.expensemgmt.exception.ResourceNotFoundException;
import com.expensemgmt.repository.ExpenseCategoryRepository;
import com.expensemgmt.repository.RoleRepository;
import com.expensemgmt.repository.SpendingPolicyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * CRUD for the data-driven policy table. Editing or creating a policy here has
 * zero effect on expense lines that were already submitted - those carry a
 * frozen snapshot (see {@link PolicyEvaluationService}) and are never
 * re-evaluated against these rows again.
 */
@Service
public class SpendingPolicyService {

    private final SpendingPolicyRepository spendingPolicyRepository;
    private final ExpenseCategoryRepository expenseCategoryRepository;
    private final RoleRepository roleRepository;
    private final AuditLogService auditLogService;

    public SpendingPolicyService(SpendingPolicyRepository spendingPolicyRepository,
                                  ExpenseCategoryRepository expenseCategoryRepository,
                                  RoleRepository roleRepository,
                                  AuditLogService auditLogService) {
        this.spendingPolicyRepository = spendingPolicyRepository;
        this.expenseCategoryRepository = expenseCategoryRepository;
        this.roleRepository = roleRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public List<SpendingPolicy> listAll() {
        return spendingPolicyRepository.findAll();
    }

    @Transactional
    public SpendingPolicy create(Long actorUserId, SpendingPolicyRequest request) {
        ExpenseCategory category = expenseCategoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category %d not found".formatted(request.categoryId())));
        Role role = request.roleId() == null ? null : roleRepository.findById(request.roleId())
                .orElseThrow(() -> new ResourceNotFoundException("Role %d not found".formatted(request.roleId())));

        SpendingPolicy policy = new SpendingPolicy();
        policy.setCategory(category);
        policy.setRole(role);
        policy.setPeriod(PolicyPeriod.valueOf(request.period()));
        policy.setLimitAmountCents(request.limitAmountCents());
        policy.setCurrency(request.currency() != null ? request.currency() : "EGP");
        policy.setEffectiveFrom(request.effectiveFrom() != null ? request.effectiveFrom() : LocalDate.now());
        policy.setEffectiveTo(request.effectiveTo());
        SpendingPolicy saved = spendingPolicyRepository.save(policy);

        auditLogService.record(actorUserId, "SpendingPolicy", saved.getId(), "CREATE", null,
                "limitAmountCents=" + saved.getLimitAmountCents());
        return saved;
    }

    /**
     * Editing a limit is done by writing a new value onto the existing row.
     * Frozen expense-line snapshots are untouched because they never join back
     * to this row's current values - they stored their own copy at submission
     * time.
     */
    @Transactional
    public SpendingPolicy updateLimit(Long actorUserId, Long policyId, Long newLimitCents) {
        SpendingPolicy policy = spendingPolicyRepository.findById(policyId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy %d not found".formatted(policyId)));
        String oldValue = "limitAmountCents=" + policy.getLimitAmountCents();
        policy.setLimitAmountCents(newLimitCents);
        SpendingPolicy saved = spendingPolicyRepository.save(policy);
        auditLogService.record(actorUserId, "SpendingPolicy", saved.getId(), "UPDATE", oldValue,
                "limitAmountCents=" + saved.getLimitAmountCents());
        return saved;
    }
}
