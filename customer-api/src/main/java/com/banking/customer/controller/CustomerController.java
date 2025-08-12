package com.banking.customer.controller;

import com.banking.common.dto.CustomerDto;
import com.banking.common.dto.CreateCustomerRequest;
import com.banking.common.dto.UpdateCustomerRequest;
import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import com.banking.customer.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Tag(name = "Customer Management", description = "APIs for managing customers")
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @Operation(summary = "Create a new customer")
    //@PreAuthorize("hasRole('ADMIN') or hasRole('CUSTOMER')")
    public ResponseEntity<CustomerDto> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerDto customerDto = customerService.createCustomer(request);
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(customerDto.getId())
                .toUri();

        // Return 202 if KYC is pending, 201 if verified
        if (customerDto.getKycStatus() == KycStatus.PENDING) {
            return ResponseEntity.accepted().header("Location", location.toString()).body(customerDto);
        } else {
            return ResponseEntity.created(location).body(customerDto);
        }
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer by ID")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and #id == principal.id) or hasRole('AUDITOR')")
    public ResponseEntity<CustomerDto> getCustomerById(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.getCustomerById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update customer profile")
    //@PreAuthorize("hasRole('ADMIN') or (hasRole('CUSTOMER') and #id == principal.id)")
    public ResponseEntity<CustomerDto> updateCustomer(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request) {
        return ResponseEntity.ok(customerService.updateCustomer(id, request));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Change customer status")
    //@PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CustomerDto> changeCustomerStatus(
            @PathVariable UUID id,
            @RequestParam CustomerStatus status) {
        return ResponseEntity.ok(customerService.changeCustomerStatus(id, status));
    }

    @GetMapping
    @Operation(summary = "Search customers with pagination and filtering")
    //@PreAuthorize("hasRole('ADMIN') or hasRole('AUDITOR')")
    public ResponseEntity<Page<CustomerDto>> searchCustomers(
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(required = false) KycStatus kycStatus,
            Pageable pageable) {
        return ResponseEntity.ok(customerService.searchCustomers(status, kycStatus, pageable));
    }
}