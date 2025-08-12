package com.banking.transaction.service;

import com.banking.common.dto.TransactionDto;
import com.banking.common.dto.TransferRequest;
import com.banking.common.enums.*;
import com.banking.common.exception.*;
import com.banking.common.integration.fx.FxRateResponse;
import com.banking.common.integration.fx.FxService;
import com.banking.common.model.Account;
import com.banking.common.model.Transaction;
import com.banking.common.model.event.TransferCompletedEvent;
import com.banking.common.repository.AccountRepository;
import com.banking.common.service.AuditService;
import com.banking.transaction.dto.FraudCheckResult;
import com.banking.transaction.messaging.producer.TransactionEventProducer;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private static final Duration REVERSAL_WINDOW = Duration.ofHours(24);
    private static final BigDecimal FX_FEE_PERCENTAGE = new BigDecimal("0.015"); // 1.5%

    private final TransactionRepository transactionRepository;
    private final FxService fxService;
    private final LimitService limitService;
    private final FraudDetectionService fraudDetectionService;
    private final AuditService auditService;
    private final TransactionEventProducer eventProducer;
    private final AccountRepository accountRepository;

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public TransactionDto transfer(TransferRequest request) {
        validateTransferRequest(request);

        String actor = SecurityContextHolder.getContext().getAuthentication().getName();

        // Get accounts from account service
        Account fromAccount = accountRepository.findByIdForUpdate(request.getFromAccountId()).orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + request.getFromAccountId()));
        Account toAccount = accountRepository.findByIdForUpdate(request.getToAccountId()).orElseThrow(() -> new EntityNotFoundException("Account not found with id: " + request.getToAccountId()));

        // Check account statuses
        if (fromAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidRequestException("Source account must be active");
        }
        if (toAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidRequestException("Destination account must be active");
        }

        // Check fraud detection
        FraudCheckResult fraudResult = fraudDetectionService.checkTransaction(
                request.getAmount(), fromAccount, toAccount);
        if (fraudResult.isFraudDetected()) {
            auditService.logAction(actor, AuditActionType.TRANSFER, request.getFromAccountId().toString(),
                    AuditResult.FAILURE,
                    java.util.Map.of("reason", "FRAUD_DETECTED", "fraudReason", fraudResult.getReason()));
            throw new FraudDetectedException("Transaction flagged as potential fraud: " + fraudResult.getReason());
        }

        // Handle currency conversion if needed
        BigDecimal amountToDebit;
        BigDecimal convertedAmount;
        BigDecimal exchangeRate = null;
        BigDecimal fxFee = null;

        if (fromAccount.getCurrency() == toAccount.getCurrency()) {
            // Same currency transfer
            amountToDebit = request.getAmount();
            convertedAmount = request.getAmount();
        } else {
            // Cross-currency transfer
            FxRateResponse rateResponse = fxService.getRate(
                    fromAccount.getCurrency(), toAccount.getCurrency());
            exchangeRate = rateResponse.getRate();

            // Calculate converted amount and apply FX fee
            fxFee = request.getAmount().multiply(new BigDecimal("0.015")); // 1.5% FX fee
            BigDecimal amountAfterFee = request.getAmount().subtract(fxFee);
            convertedAmount = amountAfterFee.multiply(exchangeRate);
            amountToDebit = request.getAmount();

            // Log FX fee
            auditService.logAction(actor, AuditActionType.FEE, fromAccount.getId().toString(),
                    AuditResult.SUCCESS,
                    Map.of(
                            "feeType", "FX_FEE",
                            "amount", fxFee.toString(),
                            "currency", fromAccount.getCurrency().name(),
                            "baseAmount", request.getAmount().toString(),
                            "percentage", "1.5%"
                    ));
        }

        // Check transfer limits
        limitService.validateTransfer(fromAccount, amountToDebit, fromAccount.getCurrency());

        // Check sufficient balance
        if (fromAccount.getBalance().compareTo(amountToDebit) < 0) {
            auditService.logAction(actor, AuditActionType.TRANSFER, request.getFromAccountId().toString(),
                    AuditResult.FAILURE,
                    java.util.Map.of("reason", "INSUFFICIENT_FUNDS"));
            throw new InsufficientFundsException("Insufficient funds in source account");
        }

        // Update balances via account service
        fromAccount.setBalance(fromAccount.getBalance().subtract(amountToDebit));
        toAccount.setBalance(toAccount.getBalance().subtract(amountToDebit));
        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        // Create transaction record
        Transaction transaction = createTransactionRecord(
                fromAccount, toAccount, request.getAmount(), exchangeRate, fxFee);

        Transaction savedTransaction = transactionRepository.save(transaction);

        // Log transaction for audit
        auditService.logTransfer(actor, savedTransaction.getId().toString(), AuditResult.SUCCESS,
                Map.of(
                        "fromAccount", savedTransaction.getFromAccountId().toString(),
                        "toAccount", savedTransaction.getToAccountId().toString(),
                        "amount", savedTransaction.getAmount().toString(),
                        "currency", savedTransaction.getCurrency().name(),
                        "fxFee", savedTransaction.getFxFee() != null ? savedTransaction.getFxFee().toString() : "0",
                        "exchangeRate", savedTransaction.getExchangeRate() != null ? savedTransaction.getExchangeRate().toString() : "N/A"
                ));

        // Publish event
        TransferCompletedEvent event = new TransferCompletedEvent();
        event.setTransactionId(savedTransaction.getId());
        event.setFromAccountId(savedTransaction.getFromAccountId());
        event.setToAccountId(savedTransaction.getToAccountId());
        event.setAmount(savedTransaction.getAmount());
        event.setCurrency(savedTransaction.getCurrency());
        event.setTransactionType(savedTransaction.getTransactionType());
        event.setFxFee(savedTransaction.getFxFee());
        event.setExchangeRate(savedTransaction.getExchangeRate());
        event.setTransactionDate(savedTransaction.getTransactionDate());
        event.setStatus(savedTransaction.getStatus());
        event.setReferenceId(savedTransaction.getReferenceId());
        eventProducer.sendTransferCompletedEvent(event);

        return mapToDto(savedTransaction);
    }

    @Transactional
    public TransactionDto reverseTransaction(UUID transactionId) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();

        // Get original transaction
        Transaction originalTransaction = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new EntityNotFoundException("Transaction not found"));

        // Validate reversal window
        if (originalTransaction.getTransactionDate().isBefore(ZonedDateTime.now().minus(REVERSAL_WINDOW))) {
            throw new ReversalWindowExpiredException("Transaction reversal window has expired (24 hours)");
        }

        // Validate transaction can be reversed
        if (originalTransaction.getStatus() != TransactionStatus.SUCCESS) {
            throw new InvalidTransactionStateException("Only successful transactions can be reversed");
        }

        // Get accounts
        Account fromAccount = accountRepository.findByIdForUpdate(originalTransaction.getToAccountId()).orElseThrow(() -> new EntityNotFoundException("Account not found for id: " + originalTransaction.getToAccountId()));
        Account toAccount = accountRepository.findByIdForUpdate(originalTransaction.getFromAccountId()).orElseThrow(() -> new EntityNotFoundException("Account not found for id: " + originalTransaction.getFromAccountId()));

        // Update balances (reverse the original transaction)
        fromAccount.setBalance(fromAccount.getBalance().add(originalTransaction.getAmount()));
        toAccount.setBalance(toAccount.getBalance().add(originalTransaction.getAmount()));
        accountRepository.save(fromAccount);
        accountRepository.save(toAccount);

        // Create reversal transaction
        Transaction reversalTransaction = Transaction.builder()
                .fromAccountId(originalTransaction.getToAccountId())
                .toAccountId(originalTransaction.getFromAccountId())
                .amount(originalTransaction.getAmount())
                .currency(originalTransaction.getCurrency())
                .transactionType(TransactionType.REVERSAL)
                .fxFee(originalTransaction.getFxFee())
                .exchangeRate(originalTransaction.getExchangeRate())
                .transactionDate(ZonedDateTime.now())
                .status(TransactionStatus.SUCCESS)
                .referenceId(originalTransaction.getId())
                .build();

        // Update original transaction status
        originalTransaction.setStatus(TransactionStatus.REVERSED);

        // Save changes
        transactionRepository.save(originalTransaction);
        Transaction savedReversal = transactionRepository.save(reversalTransaction);

        // Log reversal for audit
        auditService.logTransactionReversal(actor, savedReversal.getId().toString(), AuditResult.SUCCESS,
                Map.of(
                        "originalTransaction", originalTransaction.getId().toString(),
                        "amount", savedReversal.getAmount().toString(),
                        "currency", savedReversal.getCurrency().name()
                ));

        // Publish event
        TransferCompletedEvent event = new TransferCompletedEvent();
        event.setTransactionId(savedReversal.getId());
        event.setFromAccountId(savedReversal.getFromAccountId());
        event.setToAccountId(savedReversal.getToAccountId());
        event.setAmount(savedReversal.getAmount());
        event.setCurrency(savedReversal.getCurrency());
        event.setTransactionType(savedReversal.getTransactionType());
        event.setFxFee(savedReversal.getFxFee());
        event.setExchangeRate(savedReversal.getExchangeRate());
        event.setTransactionDate(savedReversal.getTransactionDate());
        event.setStatus(savedReversal.getStatus());
        event.setReferenceId(savedReversal.getReferenceId());
        eventProducer.sendTransferCompletedEvent(event);

        return mapToDto(savedReversal);
    }

    @Transactional(readOnly = true)
    public Page<TransactionDto> getTransactionHistory(UUID accountId,
                                                      ZonedDateTime startDate,
                                                      ZonedDateTime endDate,
                                                      Pageable pageable) {
        return transactionRepository.findTransactionsByAccountId(accountId, startDate, endDate, pageable)
                .map(this::mapToDto);
    }

    private void validateTransferRequest(TransferRequest request) {
        if (request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidRequestException("Transfer amount must be positive");
        }
    }

    private Transaction createTransactionRecord(Account fromAccount, Account toAccount,
                                                BigDecimal requestedAmount,
                                                BigDecimal exchangeRate,
                                                BigDecimal fxFee) {
        return Transaction.builder()
                .fromAccountId(fromAccount.getId())
                .toAccountId(toAccount.getId())
                .amount(requestedAmount)
                .currency(fromAccount.getCurrency())
                .transactionType(TransactionType.TRANSFER)
                .fxFee(fxFee)
                .exchangeRate(exchangeRate)
                .transactionDate(ZonedDateTime.now())
                .status(TransactionStatus.SUCCESS)
                .build();
    }

    private TransactionDto mapToDto(Transaction transaction) {
        return TransactionDto.builder()
                .id(transaction.getId())
                .fromAccountId(transaction.getFromAccountId())
                .toAccountId(transaction.getToAccountId())
                .amount(transaction.getAmount())
                .currency(transaction.getCurrency())
                .transactionType(transaction.getTransactionType())
                .fxFee(transaction.getFxFee())
                .exchangeRate(transaction.getExchangeRate())
                .transactionDate(transaction.getTransactionDate())
                .status(transaction.getStatus())
                .referenceId(transaction.getReferenceId())
                .build();
    }
}