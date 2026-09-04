package com.expensemgmt.controller;

import com.expensemgmt.reporting.AccountingExportService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "Reporting")
@RestController
@RequestMapping("/api/reports-export")
public class ReportingController {

    private final AccountingExportService accountingExportService;

    public ReportingController(AccountingExportService accountingExportService) {
        this.accountingExportService = accountingExportService;
    }

    @GetMapping("/accounting.csv")
    @PreAuthorize("hasAnyRole('FINANCE','ADMIN')")
    public ResponseEntity<String> exportAccounting(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        String csv = accountingExportService.exportCsv(from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=accounting-export.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }
}
