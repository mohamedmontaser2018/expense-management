package com.expensemgmt.repository;

import com.expensemgmt.entity.ApprovalHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalHistoryRepository extends JpaRepository<ApprovalHistory, Long> {
    List<ApprovalHistory> findByExpenseReportIdOrderByIdAsc(Long expenseReportId);
}
