package com.expensemgmt.controller;

import com.expensemgmt.dto.ReceiptDto;
import com.expensemgmt.entity.Receipt;
import com.expensemgmt.service.ReceiptService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "Receipts")
@RestController
@RequestMapping("/api/lines/{lineId}/receipts")
public class ReceiptController {

    private final ReceiptService receiptService;

    public ReceiptController(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    @PostMapping
    public ResponseEntity<ReceiptDto> attach(@PathVariable Long lineId, @RequestParam("file") MultipartFile file) {
        Receipt receipt = receiptService.attach(lineId, file);
        return ResponseEntity.ok(toDto(receipt));
    }

    @GetMapping
    public ResponseEntity<List<ReceiptDto>> list(@PathVariable Long lineId) {
        return ResponseEntity.ok(receiptService.listForLine(lineId).stream().map(this::toDto).toList());
    }

    private ReceiptDto toDto(Receipt r) {
        return new ReceiptDto(r.getId(), r.getExpenseLine().getId(), r.getFileName(), r.getContentType(), r.getFileSizeBytes(), r.getUploadedAt());
    }
}
