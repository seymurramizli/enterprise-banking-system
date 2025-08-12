package com.banking.account.service;

import com.banking.common.dto.CreateAccountRequest;
import com.banking.common.enums.AccountStatus;
import com.banking.common.enums.AccountType;
import com.banking.common.enums.Currency;
import com.banking.common.exception.EntityNotFoundException;
import com.banking.common.exception.InvalidRequestException;
import com.banking.common.model.Account;
import com.banking.common.model.event.AccountCreatedEvent;
import com.banking.common.repository.AccountRepository;
import com.banking.account.messaging.producer.AccountEventProducer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountEventProducer eventProducer;

    @InjectMocks
    private AccountService accountService;

    private CreateAccountRequest createRequest;
    private Account testAccount;

    @BeforeEach
    void setUp() {
        createRequest = new CreateAccountRequest();
        createRequest.setCustomerId(UUID.randomUUID());
        createRequest.setType(AccountType.CURRENT);
        createRequest.setCurrency(Currency.AZN);
        createRequest.setInitialBalance(new BigDecimal("1000.00"));

        testAccount = Account.builder()
                .id(UUID.randomUUID())
                .customerId(createRequest.getCustomerId())
                .accountNumber("AZN01123456789012")
                .balance(createRequest.getInitialBalance())
                .currency(createRequest.getCurrency())
                .type(createRequest.getType())
                .status(AccountStatus.ACTIVE)
                .build();
    }

    @Test
    void createAccount_ShouldCreateAccount_WhenValidRequest() {
        // Given
        when(accountRepository.save(any(Account.class))).thenReturn(testAccount);

        // When
        var result = accountService.createAccount(createRequest);

        // Then
        assertNotNull(result);
        assertEquals(testAccount.getAccountNumber(), result.getAccountNumber());
        assertEquals(testAccount.getBalance(), result.getBalance());
        assertEquals(testAccount.getCurrency(), result.getCurrency());

        // Verify interactions
        verify(accountRepository).save(any(Account.class));
        verify(eventProducer).sendAccountCreatedEvent(any(AccountCreatedEvent.class));
    }

    @Test
    void getAccountById_ShouldReturnAccount_WhenAccountExists() {
        // Given
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.of(testAccount));

        // When
        var result = accountService.getAccountById(accountId);

        // Then
        assertNotNull(result);
        assertEquals(testAccount.getId(), result.getId());
        assertEquals(testAccount.getAccountNumber(), result.getAccountNumber());
    }

    @Test
    void getAccountById_ShouldThrowException_WhenAccountNotFound() {
        // Given
        UUID accountId = UUID.randomUUID();
        when(accountRepository.findById(accountId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(EntityNotFoundException.class, () -> accountService.getAccountById(accountId));
    }

    @Test
    void blockAccount_ShouldUpdateStatus_WhenAccountIsActive() {
        // Given
        UUID accountId = UUID.randomUUID();
        Account activeAccount = testAccount.toBuilder().status(AccountStatus.ACTIVE).build();
        Account blockedAccount = testAccount.toBuilder().status(AccountStatus.BLOCKED).build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(activeAccount));
        when(accountRepository.save(any(Account.class))).thenReturn(blockedAccount);

        // When
        var result = accountService.blockAccount(accountId);

        // Then
        assertEquals(AccountStatus.BLOCKED, result.getStatus());
        verify(accountRepository).save(activeAccount);
    }

    @Test
    void blockAccount_ShouldThrowException_WhenAccountNotActive() {
        // Given
        UUID accountId = UUID.randomUUID();
        Account blockedAccount = testAccount.toBuilder().status(AccountStatus.BLOCKED).build();

        when(accountRepository.findById(accountId)).thenReturn(Optional.of(blockedAccount));

        // When & Then
        assertThrows(InvalidRequestException.class, () -> accountService.blockAccount(accountId));
    }
}