package com.expensemgmt.mapper;

import com.expensemgmt.dto.ExpenseLineDto;
import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.repository.ReceiptRepository;
import org.springframework.stereotype.Component;

@Component
public class ExpenseLineMapper {

    private final ReceiptRepository receiptRepository;

    public ExpenseLineMapper(ReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    public ExpenseLineDto toDto(ExpenseLine line) {
        int receiptCount = receiptRepository.findByExpenseLineIdOrderByIdAsc(line.getId()).size();
        return new ExpenseLineDto(
                line.getId(),
                line.getCategory().getId(),
                line.getCategory().getName(),
                line.getDescription(),
                line.getAmountCents(),
                line.getCurrency(),
                line.getExpenseDate(),
                line.isPolicyEvaluated(),
                line.isPolicyViolation(),
                line.getPolicyLimitCentsSnapshot(),
                line.getPolicyEvaluatedAt(),
                receiptCount
        );
    }
}
