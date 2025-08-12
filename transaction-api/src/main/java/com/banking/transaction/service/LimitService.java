package com.banking.transaction.service;

import com.banking.common.enums.Currency;
import com.banking.common.model.Account;
import com.banking.transaction.config.TransferLimitConfig;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Service
@RequiredArgsConstructor
public class LimitService {

    private final TransactionRepository transactionRepository;
    private final TransferLimitConfig limitConfig;

    public void validateTransfer(Account account, BigDecimal amount, Currency currency) {
        // Convert limits to the account's currency if needed
        BigDecimal maxTransactionAmount = getLimitInCurrency(limitConfig.getMaxTransactionAmount(), Currency.AZN, currency);
        BigDecimal dailyLimit = getLimitInCurrency(limitConfig.getDailyLimit(), Currency.AZN, currency);

        // Check per-transaction limit for this specific account and currency
        if (amount.compareTo(maxTransactionAmount) > 0) {
            throw new RuntimeException(
                    String.format("Transfer amount %s %s exceeds per-transaction limit of %s %s for account %s",
                            amount, currency, maxTransactionAmount, currency, account.getId()));
        }

        // Check daily limit for this specific account and currency
        ZonedDateTime startOfDay = ZonedDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        BigDecimal todayTransferred = transactionRepository.sumAmountsForAccountToday(
                account.getId(), currency, startOfDay);

        if (todayTransferred != null && todayTransferred.add(amount).compareTo(dailyLimit) > 0) {
            throw new RuntimeException(
                    String.format("Transfer would exceed daily limit. Already transferred %s %s today, " +
                                    "attempting to transfer %s %s, daily limit is %s %s for account %s",
                            todayTransferred, currency, amount, currency, dailyLimit, currency, account.getId()));
        }
    }

    private BigDecimal getLimitInCurrency(BigDecimal amount, Currency fromCurrency, Currency toCurrency) {
        if (fromCurrency == toCurrency) {
            return amount;
        }

        // Simplified conversion rates (in a real system, you'd use FX service)
        java.util.Map<Currency, BigDecimal> rates = java.util.Map.of(
                Currency.AZN, BigDecimal.ONE,
                Currency.USD, new BigDecimal("1.70"),
                Currency.EUR, new BigDecimal("1.85"),
                Currency.GBP, new BigDecimal("2.10"),
                Currency.RUB, new BigDecimal("0.019")
        );

        BigDecimal fromRate = rates.get(fromCurrency);
        BigDecimal toRate = rates.get(toCurrency);

        if (fromRate == null || toRate == null) {
            // Fallback to original amount if conversion not supported
            return amount;
        }

        // Convert: (amount * toRate) / fromRate
        return amount.multiply(toRate).divide(fromRate, 4, java.math.RoundingMode.HALF_UP);
    }
}