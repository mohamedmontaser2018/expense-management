package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.Receipt;
import com.expensemgmt.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReceiptServiceTest extends AbstractServiceIntegrationTest {

    @Autowired
    private ReceiptService receiptService;

    @Test
    void attachingAValidReceiptImageIsStoredAndListed() {
        ExpenseReport report = freshDraft("employee1", "Receipt attach test");
        ExpenseLine line = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("MEALS", 3000, LocalDate.now()));

        MockMultipartFile file = new MockMultipartFile("file", "receipt.jpg", "image/jpeg", new byte[]{1, 2, 3, 4});
        Receipt receipt = receiptService.attach(line.getId(), file);

        assertEquals("receipt.jpg", receipt.getFileName());
        assertEquals("image/jpeg", receipt.getContentType());

        List<Receipt> receipts = receiptService.listForLine(line.getId());
        assertEquals(1, receipts.size());
    }

    @Test
    void rejectsUnsupportedContentType() {
        ExpenseReport report = freshDraft("employee1", "Receipt content type test");
        ExpenseLine line = expenseReportService.addLine(report.getId(), user("employee1"),
                lineRequest("MEALS", 3000, LocalDate.now()));

        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", "hello".getBytes());
        assertThrows(BadRequestException.class, () -> receiptService.attach(line.getId(), file));
    }
}
