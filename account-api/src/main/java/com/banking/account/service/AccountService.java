package com.banking.account.service;

import com.banking.common.dto.AccountDto;
import com.banking.common.dto.CreateAccountRequest;
import com.banking.common.enums.AccountStatus;
import com.banking.common.enums.AccountType;
import com.banking.common.exception.EntityNotFoundException;
import com.banking.common.exception.InvalidRequestException;
import com.banking.common.model.Account;
import com.banking.common.model.event.AccountCreatedEvent;
import com.banking.common.util.AccountNumberGenerator;
import com.banking.common.repository.AccountRepository;
import com.banking.account.messaging.producer.AccountEventProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountEventProducer eventProducer;

    @Transactional
    public AccountDto createAccount(CreateAccountRequest request) {
        // Create account entity
        Account account = Account.builder()
                .customerId(request.getCustomerId())
                .type(request.getType())
                .currency(request.getCurrency())
                .balance(request.getInitialBalance() != null ? request.getInitialBalance() : java.math.BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .build();

        // Generate account number
        account.setAccountNumber(AccountNumberGenerator.generate(account.getCurrency()));

        // Save account
        Account savedAccount = accountRepository.save(account);

        // Publish event
        AccountCreatedEvent event = new AccountCreatedEvent();
        event.setId(savedAccount.getId());
        event.setAccountNumber(savedAccount.getAccountNumber());
        event.setBalance(savedAccount.getBalance());
        event.setCurrency(savedAccount.getCurrency());
        event.setType(savedAccount.getType());
        event.setStatus(savedAccount.getStatus());
        event.setCustomerId(savedAccount.getCustomerId());
        eventProducer.sendAccountCreatedEvent(event);

        return mapToDto(savedAccount);
    }

    @Transactional(readOnly = true)
    public AccountDto getAccountById(UUID id) {
        Account account = accountRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + id));
        return mapToDto(account);
    }

    @Transactional(readOnly = true)
    public AccountDto getAccountByNumber(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with number: " + accountNumber));
        return mapToDto(account);
    }

    @Transactional(readOnly = true)
    public List<AccountDto> getAccountsByCustomerId(UUID customerId,
                                                    AccountType type,
                                                    AccountStatus status) {
        List<Account> accounts = accountRepository.findByCustomerIdWithFilters(customerId, type, status);
        return accounts.stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public AccountDto blockAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + accountId));

        // Validate account can be blocked
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidRequestException("Only active accounts can be blocked");
        }

        account.setStatus(AccountStatus.BLOCKED);
        Account updatedAccount = accountRepository.save(account);
        return mapToDto(updatedAccount);
    }

    @Transactional
    public AccountDto closeAccount(UUID accountId) {
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + accountId));

        // Validate account can be closed
        if (account.getBalance().compareTo(java.math.BigDecimal.ZERO) > 0) {
            throw new InvalidRequestException("Account must have zero balance to be closed");
        }

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new InvalidRequestException("Account is already closed");
        }

        account.setStatus(AccountStatus.CLOSED);
        Account updatedAccount = accountRepository.save(account);
        return mapToDto(updatedAccount);
    }

    @Transactional
    public void updateAccountBalance(UUID accountId, java.math.BigDecimal newBalance) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + accountId));
        account.setBalance(newBalance);
        accountRepository.save(account);
    }

    private AccountDto mapToDto(Account account) {
        AccountDto dto = new AccountDto();
        dto.setId(account.getId());
        dto.setAccountNumber(account.getAccountNumber());
        dto.setBalance(account.getBalance());
        dto.setCurrency(account.getCurrency());
        dto.setType(account.getType());
        dto.setStatus(account.getStatus());
        dto.setCustomerId(account.getCustomerId());
        return dto;
    }
}