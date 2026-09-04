package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.Role;
import com.expensemgmt.entity.SpendingPolicy;
import com.expensemgmt.entity.User;
import com.expensemgmt.repository.SpendingPolicyRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * The spending-policy rules engine. Purely data-driven: given a category and
 * the submitting user's role(s), it looks up the applicable
 * {@link SpendingPolicy} row (role-specific override taking precedence over a
 * category-wide default) and compares the expense line's amount against the
 * resolved limit. There is no per-category if/else anywhere in this class -
 * adding a brand-new category or a stricter role override only requires a new
 * spending_policies row.
 *
 * <p>Callers MUST persist the result onto the expense line at submission time
 * (see {@code ExpenseReportService#submit}) and must never call this again to
 * "re-check" an already-submitted line - the line's policy_* columns are the
 * frozen source of truth after that point, by design.
 */
@Service
public class PolicyEvaluationService {

    private final SpendingPolicyRepository spendingPolicyRepository;

    public PolicyEvaluationService(SpendingPolicyRepository spendingPolicyRepository) {
        this.spendingPolicyRepository = spendingPolicyRepository;
    }

    public record PolicyEvaluationResult(boolean evaluated, boolean violation, SpendingPolicy matchedPolicy,
                                          Long limitCents, Instant evaluatedAt) {
        static PolicyEvaluationResult noPolicy() {
            return new PolicyEvaluationResult(true, false, null, null, Instant.now());
        }
    }

    public PolicyEvaluationResult evaluate(ExpenseLine line, User submitter) {
        Long categoryId = line.getCategory().getId();
        Long roleId = submitter.getRoles().stream().findFirst().map(Role::getId).orElse(null);
        LocalDate onDate = line.getExpenseDate() != null ? line.getExpenseDate() : LocalDate.now();

        List<SpendingPolicy> candidates = spendingPolicyRepository.findApplicablePolicies(categoryId, roleId, onDate);
        Optional<SpendingPolicy> matched = candidates.stream().findFirst();

        if (matched.isEmpty()) {
            // No policy defined for this category: nothing to violate, but the
            // evaluation still "happened" and is frozen as such.
            return PolicyEvaluationResult.noPolicy();
        }

        SpendingPolicy policy = matched.get();
        boolean violation = line.getAmountCents() != null && line.getAmountCents() > policy.getLimitAmountCents();
        return new PolicyEvaluationResult(true, violation, policy, policy.getLimitAmountCents(), Instant.now());
    }
}
