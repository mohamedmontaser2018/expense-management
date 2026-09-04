package com.expensemgmt.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Domain notification points for the approval workflow. No SMTP/SMS provider is
 * configured in this portfolio project, so the channel is structured logging -
 * each method call is exactly where a real email/push integration would be
 * plugged in without touching any calling service.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger("NOTIFICATIONS");

    public void notifyManagerApprovalNeeded(Long reportId, Long managerCandidatePoolRoleId) {
        log.info("Notification: expense report {} awaiting MANAGER approval", reportId);
    }

    public void notifyFinanceApprovalNeeded(Long reportId) {
        log.info("Notification: expense report {} awaiting FINANCE approval (policy violation or finance review)", reportId);
    }

    public void notifyEmployeeDecision(Long reportId, Long employeeUserId, String stage, boolean approved) {
        log.info("Notification: user {} - report {} {} at {} stage", employeeUserId, reportId, approved ? "APPROVED" : "REJECTED", stage);
    }

    public void notifyPaymentCompleted(Long reportId, Long employeeUserId, String reference) {
        log.info("Notification: user {} - report {} paid, reference {}", employeeUserId, reportId, reference);
    }
}
