package com.expensemgmt.mapper;

import com.expensemgmt.dto.SpendingPolicyDto;
import com.expensemgmt.entity.SpendingPolicy;
import org.springframework.stereotype.Component;

@Component
public class SpendingPolicyMapper {

    public SpendingPolicyDto toDto(SpendingPolicy policy) {
        return new SpendingPolicyDto(
                policy.getId(),
                policy.getCategory().getId(),
                policy.getCategory().getCode(),
                policy.getRole() != null ? policy.getRole().getId() : null,
                policy.getRole() != null ? policy.getRole().getName() : null,
                policy.getPeriod().name(),
                policy.getLimitAmountCents(),
                policy.getCurrency(),
                policy.getEffectiveFrom(),
                policy.getEffectiveTo()
        );
    }
}
