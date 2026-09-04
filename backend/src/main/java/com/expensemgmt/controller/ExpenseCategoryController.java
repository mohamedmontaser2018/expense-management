package com.expensemgmt.controller;

import com.expensemgmt.dto.ExpenseCategoryDto;
import com.expensemgmt.service.ExpenseCategoryService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Expense Categories")
@RestController
@RequestMapping("/api/categories")
public class ExpenseCategoryController {

    private final ExpenseCategoryService expenseCategoryService;

    public ExpenseCategoryController(ExpenseCategoryService expenseCategoryService) {
        this.expenseCategoryService = expenseCategoryService;
    }

    @GetMapping
    public ResponseEntity<List<ExpenseCategoryDto>> list() {
        List<ExpenseCategoryDto> dtos = expenseCategoryService.listAll().stream()
                .map(c -> new ExpenseCategoryDto(c.getId(), c.getCode(), c.getName(), c.getDescription()))
                .toList();
        return ResponseEntity.ok(dtos);
    }
}
