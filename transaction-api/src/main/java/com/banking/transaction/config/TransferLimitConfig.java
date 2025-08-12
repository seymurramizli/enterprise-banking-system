package com.banking.transaction.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

@Data
@Configuration
@ConfigurationProperties(prefix = "banking.transfer.limits")
public class TransferLimitConfig {
    private BigDecimal maxTransactionAmount = new BigDecimal("10000.00"); // 10,000 AZN
    private BigDecimal dailyLimit = new BigDecimal("50000.00"); // 50,000 AZN
}