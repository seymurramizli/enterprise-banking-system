package com.banking.common.dto;

import com.banking.common.enums.AccountStatus;
import com.banking.common.enums.AccountType;
import com.banking.common.enums.Currency;
import lombok.Data;
import java.math.BigDecimal;
import java.util.UUID;

@Data
public class AccountDto {
    private UUID id;
    private String accountNumber;
    private BigDecimal balance;
    private Currency currency;
    private AccountType type;
    private AccountStatus status;
    private UUID customerId; // This is important
}