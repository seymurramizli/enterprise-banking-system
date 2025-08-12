package com.banking.common.service;

import com.banking.common.enums.AuditActionType;
import com.banking.common.enums.AuditResult;
import com.banking.common.model.AuditLog;
import com.banking.common.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.ZonedDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Async
    public void logAction(String actor, AuditActionType actionType, String entityId,
                          AuditResult result, Map<String, Object> details) {
        try {
            AuditLog auditLog = AuditLog.builder()
                    .actor(actor)
                    .actionType(actionType)
                    .entityId(entityId)
                    .timestamp(ZonedDateTime.now())
                    .result(result)
                    .details(details != null ? convertMapToJsonString(details) : null)
                    .build();

            auditLogRepository.save(auditLog);

            // Also log to application logs for ELK/file integration
            log.info("AUDIT LOG - Actor: {}, Action: {}, EntityId: {}, Result: {}, Details: {}",
                    actor, actionType, entityId, result, details);

        } catch (Exception e) {
            log.error("Failed to log audit action: Actor={}, Action={}, EntityId={}, Result={}",
                    actor, actionType, entityId, result, e);
        }
    }

    // Convenience methods for specific action types
    public void logCustomerCreation(String actor, String customerId, AuditResult result, Map<String, Object> details) {
        logAction(actor, AuditActionType.CREATE_CUSTOMER, customerId, result, details);
    }

    public void logTransfer(String actor, String transactionId, AuditResult result, Map<String, Object> details) {
        logAction(actor, AuditActionType.TRANSFER, transactionId, result, details);
    }

    public void logTransactionReversal(String actor, String transactionId, AuditResult result, Map<String, Object> details) {
        logAction(actor, AuditActionType.REVERSE_TRANSACTION, transactionId, result, details);
    }

    public void logLogin(String actor, AuditResult result, Map<String, Object> details) {
        logAction(actor, AuditActionType.LOGIN, actor, result, details);
    }

    public void logLogout(String actor, AuditResult result, Map<String, Object> details) {
        logAction(actor, AuditActionType.LOGOUT, actor, result, details);
    }

    private String convertMapToJsonString(Map<String, Object> details) {
        if (details == null || details.isEmpty()) {
            return null;
        }

        // Simple conversion to JSON-like string
        return details.entrySet().stream()
                .map(entry -> "\"" + entry.getKey() + "\":\"" + entry.getValue().toString() + "\"")
                .collect(Collectors.joining(",", "{", "}"));
    }
}