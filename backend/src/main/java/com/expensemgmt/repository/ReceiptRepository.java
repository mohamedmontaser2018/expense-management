package com.expensemgmt.repository;

import com.expensemgmt.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByExpenseLineIdOrderByIdAsc(Long expenseLineId);
}
