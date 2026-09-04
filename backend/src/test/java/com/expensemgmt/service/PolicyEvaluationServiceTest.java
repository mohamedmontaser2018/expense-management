package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.User;
import com.expensemgmt.service.PolicyEvaluationService.PolicyEvaluationResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolicyEvaluationServiceTest extends AbstractServiceIntegrationTest {

    @Autowired
    private PolicyEvaluationService policyEvaluationService;

    private ExpenseLine hotelLine(long amountCents) {
        ExpenseLine line = new ExpenseLine();
        line.setCategory(category("HOTEL"));
        line.setAmountCents(amountCents);
        line.setCurrency("EGP");
        line.setExpenseDate(LocalDate.now());
        return line;
    }

    @Test
    void withinPolicy_forEmployeeRole_isNotAViolation() {
        User employee = user("employee1"); // default HOTEL limit is 300000 cents = 3000 EGP/night
        PolicyEvaluationResult result = policyEvaluationService.evaluate(hotelLine(250000), employee);

        assertTrue(result.evaluated());
        assertFalse(result.violation());
        assertEquals(300000L, result.limitCents());
    }

    @Test
    void overPolicy_forEmployeeRole_isFlaggedAsViolation() {
        User employee = user("employee1");
        PolicyEvaluationResult result = policyEvaluationService.evaluate(hotelLine(350000), employee);

        assertTrue(result.evaluated());
        assertTrue(result.violation());
        assertEquals(300000L, result.limitCents());
    }

    @Test
    void roleSpecificPolicyOverride_takesPrecedenceOverCategoryWideDefault() {
        // Manager role has a role-scoped HOTEL override of 450000 cents/night vs the
        // 300000 cents default - an amount between the two must be flagged as a
        // violation for an employee but pass cleanly for a manager, proving the
        // lookup is genuinely role-aware and not a single hardcoded limit.
        User manager = user("manager1");
        User employee = user("employee1");

        PolicyEvaluationResult managerResult = policyEvaluationService.evaluate(hotelLine(400000), manager);
        PolicyEvaluationResult employeeResult = policyEvaluationService.evaluate(hotelLine(400000), employee);

        assertFalse(managerResult.violation(), "manager override limit (4500 EGP) should cover 4000 EGP");
        assertEquals(450000L, managerResult.limitCents());

        assertTrue(employeeResult.violation(), "default limit (3000 EGP) should not cover 4000 EGP");
        assertEquals(300000L, employeeResult.limitCents());
    }
}
