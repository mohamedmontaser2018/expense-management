package com.expensemgmt.repository;

import com.expensemgmt.entity.ExpenseReport;
import com.expensemgmt.entity.ExpenseReportStatus;
import com.expensemgmt.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

public interface ExpenseReportRepository extends JpaRepository<ExpenseReport, Long>, JpaSpecificationExecutor<ExpenseReport> {

    Optional<ExpenseReport> findByIdAndUserId(Long id, Long userId);

    @Query("SELECT r FROM ExpenseReport r LEFT JOIN FETCH r.lines WHERE r.id = :id")
    Optional<ExpenseReport> findByIdFetchLines(@Param("id") Long id);

    /**
     * Guarded status transition: the UPDATE ... WHERE status = :expectedStatus
     * clause makes this atomic at the database row level. Under Postgres'
     * READ COMMITTED default, two concurrent UPDATEs against the same row
     * serialize on the row lock - only the first to commit sees its WHERE
     * clause still match, so exactly one of two concurrent calls returns 1 and
     * the other returns 0 ("already processed"). No separate read-then-write
     * race window exists because the check and the write are the same statement.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
            UPDATE ExpenseReport r
               SET r.status = :newStatus,
                   r.managerDecidedAt = :decidedAt,
                   r.managerDecidedBy = :actor,
                   r.updatedAt = :decidedAt,
                   r.updatedBy = :actorUsername,
                   r.version = r.version + 1
             WHERE r.id = :id
               AND r.status = :expectedStatus
            """)
    int tryManagerDecision(@Param("id") Long id,
                            @Param("expectedStatus") ExpenseReportStatus expectedStatus,
                            @Param("newStatus") ExpenseReportStatus newStatus,
                            @Param("actor") User actor,
                            @Param("actorUsername") String actorUsername,
                            @Param("decidedAt") Instant decidedAt);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
            UPDATE ExpenseReport r
               SET r.status = :newStatus,
                   r.financeDecidedAt = :decidedAt,
                   r.financeDecidedBy = :actor,
                   r.updatedAt = :decidedAt,
                   r.updatedBy = :actorUsername,
                   r.version = r.version + 1
             WHERE r.id = :id
               AND r.status = :expectedStatus
            """)
    int tryFinanceDecision(@Param("id") Long id,
                            @Param("expectedStatus") ExpenseReportStatus expectedStatus,
                            @Param("newStatus") ExpenseReportStatus newStatus,
                            @Param("actor") User actor,
                            @Param("actorUsername") String actorUsername,
                            @Param("decidedAt") Instant decidedAt);

    /**
     * Atomically pays a report: allowed either from FINANCE_APPROVED (any report)
     * or from MANAGER_APPROVED when the report has no policy violation. A
     * violating report stuck at MANAGER_APPROVED will not match this WHERE
     * clause and the update affects 0 rows - callers must route it through
     * finance approval first.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
            UPDATE ExpenseReport r
               SET r.status = com.expensemgmt.entity.ExpenseReportStatus.PAID,
                   r.paidAt = :paidAt,
                   r.updatedAt = :paidAt,
                   r.updatedBy = :actorUsername,
                   r.version = r.version + 1
             WHERE r.id = :id
               AND ( r.status = com.expensemgmt.entity.ExpenseReportStatus.FINANCE_APPROVED
                     OR (r.status = com.expensemgmt.entity.ExpenseReportStatus.MANAGER_APPROVED AND r.hasPolicyViolation = false) )
            """)
    int tryMarkPaid(@Param("id") Long id,
                     @Param("actorUsername") String actorUsername,
                     @Param("paidAt") Instant paidAt);
}
