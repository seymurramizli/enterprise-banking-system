package com.banking.common.integration.payment;

import java.math.BigDecimal;
import java.util.UUID;

public interface PaymentService {
    PaymentResult processPayment(UUID accountId, BigDecimal amount, String currency);
}