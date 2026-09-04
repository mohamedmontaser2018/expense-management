package com.expensemgmt.controller;

import com.expensemgmt.dto.SpendingPolicyDto;
import com.expensemgmt.dto.SpendingPolicyRequest;
import com.expensemgmt.entity.SpendingPolicy;
import com.expensemgmt.mapper.SpendingPolicyMapper;
import com.expensemgmt.security.SecurityUtils;
import com.expensemgmt.service.SpendingPolicyService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "Spending Policies")
@RestController
@RequestMapping("/api/policies")
public class SpendingPolicyController {

    private final SpendingPolicyService spendingPolicyService;
    private final SpendingPolicyMapper spendingPolicyMapper;
    private final SecurityUtils securityUtils;

    public SpendingPolicyController(SpendingPolicyService spendingPolicyService,
                                     SpendingPolicyMapper spendingPolicyMapper,
                                     SecurityUtils securityUtils) {
        this.spendingPolicyService = spendingPolicyService;
        this.spendingPolicyMapper = spendingPolicyMapper;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<List<SpendingPolicyDto>> list() {
        return ResponseEntity.ok(spendingPolicyService.listAll().stream().map(spendingPolicyMapper::toDto).toList());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SpendingPolicyDto> create(@Valid @RequestBody SpendingPolicyRequest request) {
        SpendingPolicy saved = spendingPolicyService.create(securityUtils.currentUser().getId(), request);
        return ResponseEntity.ok(spendingPolicyMapper.toDto(saved));
    }

    @PatchMapping("/{id}/limit")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SpendingPolicyDto> updateLimit(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        SpendingPolicy saved = spendingPolicyService.updateLimit(securityUtils.currentUser().getId(), id, body.get("limitAmountCents"));
        return ResponseEntity.ok(spendingPolicyMapper.toDto(saved));
    }
}
