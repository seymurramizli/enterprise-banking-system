package com.banking.transaction.service;

import com.banking.common.model.Account;
import com.banking.transaction.dto.FraudCheckResult;
import com.banking.transaction.repository.TransactionRepository;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FraudDetectionService {

    private final TransactionRepository transactionRepository;

    public FraudCheckResult checkTransaction(BigDecimal amount, Account fromAccount, Account toAccount) {
        if (isLargeTransactionFromNewAccount(amount, fromAccount)) {
            FraudCheckResult result = new FraudCheckResult();
            result.setFraudDetected(true);
            result.setReason("LARGE_TRANSACTION_FROM_NEW_ACCOUNT");
            return result;
        }

        return new FraudCheckResult();
    }

    private boolean hasRapidConsecutiveTransfers(UUID accountId) {
        ZonedDateTime oneMinuteAgo = ZonedDateTime.now().minusMinutes(1);
        long recentTransferCount = transactionRepository.countRecentTransfers(accountId, oneMinuteAgo);
        return recentTransferCount > 3; // More than 3 transfers in 1 minute
    }

    private boolean isLargeTransactionFromNewAccount(BigDecimal amount, Account account) {
        // Check if account is new (created within last 7 days)
        long daysSinceCreation = ChronoUnit.DAYS.between(
                account.getCreatedAt().toLocalDate(),
                LocalDate.now()
        );

        // Define large transaction threshold
        BigDecimal largeAmountThreshold = new BigDecimal("5000"); // 5000 in account currency

        return daysSinceCreation < 7 && amount.compareTo(largeAmountThreshold) > 0;
    }
}

