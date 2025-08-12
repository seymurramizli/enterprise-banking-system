package com.banking.transaction.controller;

import com.banking.common.dto.TransactionDto;
import com.banking.common.dto.TransferRequest;
import com.banking.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.ZonedDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transaction Management", description = "APIs for managing transactions")
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/transfer")
    @Operation(summary = "Perform a money transfer")
    //@PreAuthorize("hasRole('ADMIN') or hasRole('CUSTOMER')")
    public ResponseEntity<TransactionDto> transfer(@Valid @RequestBody TransferRequest request) {
        return ResponseEntity.ok(transactionService.transfer(request));
    }

    @PostMapping("/{id}/reverse")
    @Operation(summary = "Reverse a transaction")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @transactionSecurityService.canReverseTransaction(#id, principal.id))")
    public ResponseEntity<TransactionDto> reverseTransaction(@PathVariable UUID id) {
        return ResponseEntity.ok(transactionService.reverseTransaction(id));
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Get transaction history for an account")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @transactionSecurityService.isAccountOwner(#accountId, principal.id)) or hasRole('AUDITOR')")
    public ResponseEntity<Page<TransactionDto>> getTransactionHistory(
            @PathVariable UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) ZonedDateTime endDate,
            Pageable pageable) {
        return ResponseEntity.ok(transactionService.getTransactionHistory(accountId, startDate, endDate, pageable));
    }
}