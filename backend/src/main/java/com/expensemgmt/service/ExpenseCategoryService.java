package com.expensemgmt.service;

import com.expensemgmt.entity.ExpenseCategory;
import com.expensemgmt.exception.ResourceNotFoundException;
import com.expensemgmt.repository.ExpenseCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExpenseCategoryService {

    private final ExpenseCategoryRepository expenseCategoryRepository;

    public ExpenseCategoryService(ExpenseCategoryRepository expenseCategoryRepository) {
        this.expenseCategoryRepository = expenseCategoryRepository;
    }

    @Transactional
    public List<ExpenseCategory> listAll() {
        return expenseCategoryRepository.findAll();
    }

    @Transactional
    public ExpenseCategory get(Long id) {
        return expenseCategoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category %d not found".formatted(id)));
    }
}
