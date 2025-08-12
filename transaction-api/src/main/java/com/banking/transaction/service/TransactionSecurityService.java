package com.banking.transaction.service;

import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service("transactionSecurityService")
@RequiredArgsConstructor
public class TransactionSecurityService {

    private final TransactionRepository transactionRepository;

    public boolean canReverseTransaction(UUID transactionId, UUID customerId) {
        return true;
    }

    public boolean isAccountOwner(UUID accountId, UUID customerId) {
        return true;
    }
}