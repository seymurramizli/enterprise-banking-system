package com.banking.customer.service;

import com.banking.common.dto.CustomerDto;
import com.banking.common.dto.CreateCustomerRequest;
import com.banking.common.dto.UpdateCustomerRequest;
import com.banking.common.enums.AuditActionType;
import com.banking.common.enums.AuditResult;
import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import com.banking.common.exception.EntityNotFoundException;
import com.banking.common.exception.InvalidRequestException;
import com.banking.common.model.Customer;
import com.banking.common.model.event.CustomerCreatedEvent;
import com.banking.common.service.AuditService;
import com.banking.customer.repository.CustomerRepository;
import com.banking.customer.messaging.producer.CustomerEventProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerEventProducer eventProducer;
    private final CustomerNotificationService notificationService;
    private final KycService kycService;
    private final AuditService auditService;

    @Transactional
    public CustomerDto createCustomer(CreateCustomerRequest request) {
        String actor = "system";

        if (customerRepository.findByEmail(request.getEmail()).isPresent()) {
            auditService.logCustomerCreation(actor, "N/A", AuditResult.FAILURE,
                    Map.of("reason", "EMAIL_EXISTS", "email", request.getEmail()));
            throw new InvalidRequestException("Email already exists");
        }

        Customer customer = Customer.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .dateOfBirth(request.getDateOfBirth())
                .status(CustomerStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .build();

        Customer savedCustomer = customerRepository.save(customer);

        // Simulate KYC process
        kycService.startKycVerification(savedCustomer);

        // Send welcome email
        notificationService.sendWelcomeEmail(savedCustomer);

        CustomerDto customerDto = new CustomerDto();
        customerDto.setId(savedCustomer.getId());
        customerDto.setFullName(savedCustomer.getFullName());
        customerDto.setEmail(savedCustomer.getEmail());
        customerDto.setPhoneNumber(savedCustomer.getPhoneNumber());
        customerDto.setDateOfBirth(savedCustomer.getDateOfBirth());
        customerDto.setStatus(savedCustomer.getStatus());
        customerDto.setKycStatus(savedCustomer.getKycStatus());

        // Log successful customer creation
        auditService.logCustomerCreation(actor, savedCustomer.getId().toString(), AuditResult.SUCCESS,
                Map.of("fullName", savedCustomer.getFullName(), "email", savedCustomer.getEmail()));

        // Publish event
        CustomerCreatedEvent event = new CustomerCreatedEvent();
        event.setId(savedCustomer.getId());
        event.setFullName(savedCustomer.getFullName());
        event.setEmail(savedCustomer.getEmail());
        event.setPhoneNumber(savedCustomer.getPhoneNumber());
        event.setDateOfBirth(savedCustomer.getDateOfBirth());
        event.setKycStatus(savedCustomer.getKycStatus());

        eventProducer.sendCustomerCreatedEvent(event);

        return customerDto;
    }

    @Transactional(readOnly = true)
    public CustomerDto getCustomerById(UUID id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Customer not found with id: " + id));

        CustomerDto dto = new CustomerDto();
        dto.setId(customer.getId());
        dto.setFullName(customer.getFullName());
        dto.setEmail(customer.getEmail());
        dto.setPhoneNumber(customer.getPhoneNumber());
        dto.setDateOfBirth(customer.getDateOfBirth());
        dto.setStatus(customer.getStatus());
        dto.setKycStatus(customer.getKycStatus());
        return dto;
    }

    @Transactional
    public CustomerDto updateCustomer(UUID id, UpdateCustomerRequest request) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Customer not found with id: " + id));

        if (customer.getKycStatus() == KycStatus.VERIFIED) {
            // Can't change email or phone after verification in this simple example
            customer.setFullName(request.getFullName());
            customer.setDateOfBirth(request.getDateOfBirth());
        } else {
            customer.setFullName(request.getFullName());
            customer.setEmail(request.getEmail());
            customer.setPhoneNumber(request.getPhoneNumber());
            customer.setDateOfBirth(request.getDateOfBirth());
        }

        Customer updatedCustomer = customerRepository.save(customer);
        CustomerDto dto = new CustomerDto();
        dto.setId(updatedCustomer.getId());
        dto.setFullName(updatedCustomer.getFullName());
        dto.setEmail(updatedCustomer.getEmail());
        dto.setPhoneNumber(updatedCustomer.getPhoneNumber());
        dto.setDateOfBirth(updatedCustomer.getDateOfBirth());
        dto.setStatus(updatedCustomer.getStatus());
        dto.setKycStatus(updatedCustomer.getKycStatus());
        return dto;
    }

    @Transactional
    public CustomerDto changeCustomerStatus(UUID id, CustomerStatus status) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Customer not found with id: " + id));
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();

        if (customer.getStatus() == CustomerStatus.BLOCKED && status == CustomerStatus.ACTIVE) {
            throw new InvalidRequestException("Cannot reactivate a blocked account directly");
        }

        customer.setStatus(status);
        Customer updatedCustomer = customerRepository.save(customer);

        auditService.logAction(actor, AuditActionType.UPDATE_CUSTOMER, id.toString(),
                AuditResult.SUCCESS, Map.of("newStatus", status.name()));

        CustomerDto dto = new CustomerDto();
        dto.setId(updatedCustomer.getId());
        dto.setFullName(updatedCustomer.getFullName());
        dto.setEmail(updatedCustomer.getEmail());
        dto.setPhoneNumber(updatedCustomer.getPhoneNumber());
        dto.setDateOfBirth(updatedCustomer.getDateOfBirth());
        dto.setStatus(updatedCustomer.getStatus());
        dto.setKycStatus(updatedCustomer.getKycStatus());

        // Notify about status change
        if (status == CustomerStatus.VERIFIED) {
            notificationService.sendKycStatusUpdateEmail(updatedCustomer);
        }

        return dto;
    }

    @Transactional(readOnly = true)
    public Page<CustomerDto> searchCustomers(CustomerStatus status, KycStatus kycStatus, Pageable pageable) {
        return customerRepository.searchCustomers(status, kycStatus, pageable)
                .map(customer -> {
                    CustomerDto dto = new CustomerDto();
                    dto.setId(customer.getId());
                    dto.setFullName(customer.getFullName());
                    dto.setEmail(customer.getEmail());
                    dto.setPhoneNumber(customer.getPhoneNumber());
                    dto.setDateOfBirth(customer.getDateOfBirth());
                    dto.setStatus(customer.getStatus());
                    dto.setKycStatus(customer.getKycStatus());
                    return dto;
                });
    }
}