package com.banking.common.integration.payment;

import lombok.Data;

@Data
public class PaymentResult {
    private boolean success;
    private String transactionId;
    private String message;
}