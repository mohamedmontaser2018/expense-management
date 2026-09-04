package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseLine;
import com.expensemgmt.entity.Receipt;
import com.expensemgmt.exception.BadRequestException;
import com.expensemgmt.exception.ResourceNotFoundException;
import com.expensemgmt.repository.ExpenseLineRepository;
import com.expensemgmt.repository.ReceiptRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReceiptService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");

    private final ReceiptRepository receiptRepository;
    private final ExpenseLineRepository expenseLineRepository;
    private final Path storageRoot;

    public ReceiptService(ReceiptRepository receiptRepository,
                           ExpenseLineRepository expenseLineRepository,
                           @Value("${expense-mgmt.receipts.storage-dir:./data/receipts}") String storageDir) {
        this.receiptRepository = receiptRepository;
        this.expenseLineRepository = expenseLineRepository;
        this.storageRoot = Path.of(storageDir);
    }

    @Transactional
    public Receipt attach(Long lineId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Receipt file is required");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Unsupported receipt content type: " + contentType);
        }

        ExpenseLine line = expenseLineRepository.findById(lineId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense line %d not found".formatted(lineId)));

        try {
            Files.createDirectories(storageRoot);
            String storedName = UUID.randomUUID() + "-" + sanitize(file.getOriginalFilename());
            Path target = storageRoot.resolve(storedName);
            file.transferTo(target);

            Receipt receipt = new Receipt();
            receipt.setExpenseLine(line);
            receipt.setFileName(file.getOriginalFilename() != null ? file.getOriginalFilename() : storedName);
            receipt.setContentType(contentType);
            receipt.setFileSizeBytes(file.getSize());
            receipt.setStoragePath(target.toString());
            receipt.setUploadedAt(Instant.now());
            return receiptRepository.save(receipt);
        } catch (IOException e) {
            throw new BadRequestException("Failed to store receipt: " + e.getMessage());
        }
    }

    @Transactional
    public List<Receipt> listForLine(Long lineId) {
        return receiptRepository.findByExpenseLineIdOrderByIdAsc(lineId);
    }

    private String sanitize(String name) {
        if (name == null) {
            return "receipt";
        }
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
