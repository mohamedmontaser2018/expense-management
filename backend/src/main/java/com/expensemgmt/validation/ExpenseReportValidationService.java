package com.expensemgmt.validation;

import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.exception.ConflictException;
import org.springframework.stereotype.Component;

@Component
public class ExpenseReportValidationService {

    /**
     * Lines may only be added/edited/removed while the report is still DRAFT.
     * Once submitted, the report (and its total) is locked.
     */
    public void assertEditable(ExpenseReport report) {
        if (report.getStatus() != ExpenseReportStatus.DRAFT) {
            throw new ConflictException(
                    "Expense report %d is %s and can no longer be edited - only DRAFT reports accept line changes"
                            .formatted(report.getId(), report.getStatus()));
        }
    }

    public void assertSubmittable(ExpenseReport report) {
        if (report.getStatus() != ExpenseReportStatus.DRAFT) {
            throw new ConflictException(
                    "Expense report %d is %s and cannot be submitted again".formatted(report.getId(), report.getStatus()));
        }
        if (report.getLines().isEmpty()) {
            throw new ConflictException("Expense report %d has no lines to submit".formatted(report.getId()));
        }
    }
}
