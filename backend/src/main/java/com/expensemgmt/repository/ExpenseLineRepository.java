package com.expensemgmt.repository;

import com.expensemgmt.entity.ExpenseLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExpenseLineRepository extends JpaRepository<ExpenseLine, Long> {

    List<ExpenseLine> findByExpenseReportIdOrderByIdAsc(Long expenseReportId);

    @Query("SELECT COALESCE(SUM(l.amountCents), 0) FROM ExpenseLine l WHERE l.expenseReport.id = :reportId")
    long sumAmountCentsByReportId(@Param("reportId") Long reportId);

    @Query("SELECT COUNT(l) > 0 FROM ExpenseLine l WHERE l.expenseReport.id = :reportId AND l.policyViolation = true")
    boolean existsViolationByReportId(@Param("reportId") Long reportId);
}
