package com.expensemgmt.mapper;

import com.expensemgmt.dto.ExpenseReportDto;
import com.expensemgmt.entity.ExpenseReport;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ExpenseReportMapper {

    private final ExpenseLineMapper expenseLineMapper;

    public ExpenseReportMapper(ExpenseLineMapper expenseLineMapper) {
        this.expenseLineMapper = expenseLineMapper;
    }

    public ExpenseReportDto toDto(ExpenseReport report) {
        List<com.expensemgmt.dto.ExpenseLineDto> lines = report.getLines().stream()
                .map(expenseLineMapper::toDto)
                .toList();
        return new ExpenseReportDto(
                report.getId(),
                report.getUser().getId(),
                report.getUser().getFullName(),
                report.getTitle(),
                report.getCurrency(),
                report.getTotalAmountCents(),
                report.isHasPolicyViolation(),
                report.getStatus().name(),
                report.getSubmittedAt(),
                report.getManagerDecidedAt(),
                report.getFinanceDecidedAt(),
                report.getPaidAt(),
                lines
        );
    }
}
