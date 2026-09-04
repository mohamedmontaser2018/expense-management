package com.expensemgmt.repository;

import com.expensemgmt.entity.SpendingPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SpendingPolicyRepository extends JpaRepository<SpendingPolicy, Long> {

    /**
     * All active, currently-effective policies for a category, role-specific ones
     * first so callers can pick the most specific match (role-scoped over
     * category-wide). This is the data-driven lookup - no per-category if/else.
     */
    @Query("""
            SELECT sp FROM SpendingPolicy sp
            WHERE sp.category.id = :categoryId
              AND sp.status = com.expensemgmt.entity.RecordStatus.ACTIVE
              AND sp.effectiveFrom <= :onDate
              AND (sp.effectiveTo IS NULL OR sp.effectiveTo >= :onDate)
              AND (sp.role.id = :roleId OR sp.role IS NULL)
            ORDER BY CASE WHEN sp.role.id = :roleId THEN 0 ELSE 1 END, sp.id DESC
            """)
    List<SpendingPolicy> findApplicablePolicies(@Param("categoryId") Long categoryId,
                                                 @Param("roleId") Long roleId,
                                                 @Param("onDate") LocalDate onDate);

    List<SpendingPolicy> findByCategoryIdOrderByIdDesc(Long categoryId);
}
