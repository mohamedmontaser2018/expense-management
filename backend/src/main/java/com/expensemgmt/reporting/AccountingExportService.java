package com.expensemgmt.reporting;

import com.expensemgmt.entity.AccountingEntry;
import com.expensemgmt.repository.AccountingEntryRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
public class AccountingExportService {

    private final AccountingEntryRepository accountingEntryRepository;

    public AccountingExportService(AccountingEntryRepository accountingEntryRepository) {
        this.accountingEntryRepository = accountingEntryRepository;
    }

    /** Renders a CSV export of accounting entries for [from, to] - amounts converted from cents only at display time. */
    public String exportCsv(LocalDate from, LocalDate to) {
        List<AccountingEntry> entries = accountingEntryRepository.findByEntryDateBetweenOrderByEntryDateAsc(from, to);
        StringBuilder sb = new StringBuilder("entry_date,expense_report_id,account_code,debit,credit,description\n");
        for (AccountingEntry e : entries) {
            sb.append(e.getEntryDate()).append(',')
                    .append(e.getExpenseReport().getId()).append(',')
                    .append(e.getAccountCode()).append(',')
                    .append(centsToDecimal(e.getDebitCents())).append(',')
                    .append(centsToDecimal(e.getCreditCents())).append(',')
                    .append('"').append(e.getDescription() == null ? "" : e.getDescription().replace("\"", "'")).append('"')
                    .append('\n');
        }
        return sb.toString();
    }

    private BigDecimal centsToDecimal(Long cents) {
        return BigDecimal.valueOf(cents == null ? 0L : cents, 2).setScale(2, RoundingMode.UNNECESSARY);
    }
}
