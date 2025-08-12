package com.banking.common.model.event;

import com.banking.common.enums.Currency;
import com.banking.common.enums.TransactionStatus;
import com.banking.common.enums.TransactionType;
import lombok.Data;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
public class TransferCompletedEvent {
    private UUID transactionId;
    private UUID fromAccountId;
    private UUID toAccountId;
    private BigDecimal amount;
    private Currency currency;
    private TransactionType transactionType;
    private BigDecimal fxFee;
    private BigDecimal exchangeRate;
    private ZonedDateTime transactionDate;
    private TransactionStatus status;
    private UUID referenceId;
}