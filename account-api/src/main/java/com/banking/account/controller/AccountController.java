package com.banking.account.controller;

import com.banking.common.dto.AccountDto;
import com.banking.common.dto.CreateAccountRequest;
import com.banking.common.enums.AccountStatus;
import com.banking.common.enums.AccountType;
import com.banking.account.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/accounts")
@RequiredArgsConstructor
@Tag(name = "Account Management", description = "APIs for managing accounts")
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    @Operation(summary = "Create a new account")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and #request.customerId == principal.id)")
    public ResponseEntity<AccountDto> createAccount(@Valid @RequestBody CreateAccountRequest request) {
        AccountDto accountDto = accountService.createAccount(request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(accountDto.getId())
                .toUri();
        return ResponseEntity.created(location).body(accountDto);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get account by ID")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @accountSecurityService.isAccountOwner(#id, principal.id)) or hasRole('AUDITOR')")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    @GetMapping("/number/{accountNumber}")
    @Operation(summary = "Get account by account number")
    //@PreAuthorize("hasRole('ADMIN') or hasRole('CUSTOMER') or hasRole('AUDITOR')")
    public ResponseEntity<AccountDto> getAccountByNumber(@PathVariable String accountNumber) {
        return ResponseEntity.ok(accountService.getAccountByNumber(accountNumber));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get accounts by customer ID")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and #customerId == principal.id) or hasRole('AUDITOR')")
    public ResponseEntity<List<AccountDto>> getAccountsByCustomerId(
            @PathVariable UUID customerId,
            @RequestParam(required = false) AccountType type,
            @RequestParam(required = false) AccountStatus status) {
        return ResponseEntity.ok(accountService.getAccountsByCustomerId(customerId, type, status));
    }

    @PatchMapping("/{id}/block")
    @Operation(summary = "Block an account")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @accountSecurityService.isAccountOwner(#id, principal.id))")
    public ResponseEntity<AccountDto> blockAccount(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.blockAccount(id));
    }

    @PatchMapping("/{id}/close")
    @Operation(summary = "Close an account")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @accountSecurityService.isAccountOwner(#id, principal.id))")
    public ResponseEntity<AccountDto> closeAccount(@PathVariable UUID id) {
        return ResponseEntity.ok(accountService.closeAccount(id));
    }

    @PutMapping("/{id}/balance")
    @Operation(summary = "Update account balance")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and @accountSecurityService.isAccountOwner(#id, principal.id))")
    public ResponseEntity<AccountDto> updateAccountBalance(
            @PathVariable UUID id,
            @RequestParam BigDecimal newBalance) {
        accountService.updateAccountBalance(id, newBalance);
        return ResponseEntity.ok(accountService.getAccountById(id));
    }
}