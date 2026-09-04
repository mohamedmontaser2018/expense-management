package com.expensemgmt.service;

import com.expensemgmt.dto.CreateReportRequest;
import com.expensemgmt.dto.ExpenseLineRequest;
import com.expensemgmt.entity.ExpenseCategory;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.User;
import com.expensemgmt.repository.ExpenseCategoryRepository;
import com.expensemgmt.repository.ExpenseReportRepository;
import com.expensemgmt.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractServiceIntegrationTest {

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected ExpenseCategoryRepository expenseCategoryRepository;

    @Autowired
    protected ExpenseReportRepository expenseReportRepository;

    @Autowired
    protected ExpenseReportService expenseReportService;

    protected User user(String username) {
        return userRepository.findByUsername(username).orElseThrow();
    }

    protected ExpenseCategory category(String code) {
        return expenseCategoryRepository.findByCode(code).orElseThrow();
    }

    protected ExpenseReport freshDraft(String owner, String title) {
        return expenseReportService.createReport(user(owner), new CreateReportRequest(title, "EGP"));
    }

    protected ExpenseLineRequest lineRequest(String categoryCode, long amountCents, LocalDate date) {
        return new ExpenseLineRequest(category(categoryCode).getId(), "test line", amountCents, "EGP", date);
    }
}
