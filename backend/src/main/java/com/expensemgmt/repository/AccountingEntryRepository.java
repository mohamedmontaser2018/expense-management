package com.expensemgmt.repository;

import com.expensemgmt.entity.AccountingEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AccountingEntryRepository extends JpaRepository<AccountingEntry, Long> {
    List<AccountingEntry> findByExpenseReportId(Long expenseReportId);
    List<AccountingEntry> findByEntryDateBetweenOrderByEntryDateAsc(LocalDate from, LocalDate to);
}
