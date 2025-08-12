package com.banking.account.service;

import com.banking.common.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service("accountSecurityService")
@RequiredArgsConstructor
public class AccountSecurityService {

    private final AccountRepository accountRepository;

    public boolean isAccountOwner(UUID accountId, UUID customerId) {
        return accountRepository.findById(accountId)
                .map(account -> account.getCustomerId().equals(customerId))
                .orElse(false);
    }
}