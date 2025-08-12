package com.banking.transaction.service;

import com.banking.common.integration.payment.PaymentResult;
import com.banking.common.integration.payment.PaymentService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "payment.service.mock", havingValue = "true", matchIfMissing = true)
public class MockPaymentService implements PaymentService {

    @Override
    public PaymentResult processPayment(UUID accountId, BigDecimal amount, String currency) {
        // Simulate payment processing
        PaymentResult result = new PaymentResult();
        result.setSuccess(Math.random() > 0.1); // 90% success rate
        result.setTransactionId(UUID.randomUUID().toString());
        result.setMessage(result.isSuccess() ? "Payment processed successfully" : "Payment failed");
        return result;
    }
}