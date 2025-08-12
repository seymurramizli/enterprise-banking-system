package com.banking.customer.service;

import com.banking.common.dto.CreateCustomerRequest;
import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import com.banking.common.exception.InvalidRequestException;
import com.banking.common.model.Customer;
import com.banking.common.model.event.CustomerCreatedEvent;
import com.banking.common.service.AuditService;
import com.banking.customer.messaging.producer.CustomerEventProducer;
import com.banking.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerEventProducer eventProducer;

    @Mock
    private CustomerNotificationService notificationService;

    @Mock
    private KycService kycService;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private CustomerService customerService;

    private CreateCustomerRequest createRequest;
    private Customer testCustomer;

    @BeforeEach
    void setUp() {
        createRequest = new CreateCustomerRequest();
        createRequest.setFullName("John Doe");
        createRequest.setEmail("john.doe@example.com");
        createRequest.setPhoneNumber("+994123456789");
        createRequest.setDateOfBirth(LocalDate.of(1990, 1, 1));

        testCustomer = Customer.builder()
                .id(UUID.randomUUID())
                .fullName("John Doe")
                .email("john.doe@example.com")
                .phoneNumber("+994123456789")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .status(CustomerStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .build();
    }

    @Test
    void createCustomer_ShouldCreateCustomer_WhenValidRequest() {
        // Given
        when(customerRepository.findByEmail(createRequest.getEmail())).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenReturn(testCustomer);

        // When
        var result = customerService.createCustomer(createRequest);

        // Then
        assertNotNull(result);
        assertEquals("John Doe", result.getFullName());
        assertEquals(CustomerStatus.ACTIVE, result.getStatus());
        assertEquals(KycStatus.PENDING, result.getKycStatus());

        // Verify interactions
        verify(customerRepository).save(any(Customer.class));
        verify(eventProducer).sendCustomerCreatedEvent(any(CustomerCreatedEvent.class));
        verify(notificationService).sendWelcomeEmail(any(Customer.class));
        verify(kycService).startKycVerification(any(Customer.class));
    }

    @Test
    void createCustomer_ShouldThrowException_WhenEmailAlreadyExists() {
        // Given
        when(customerRepository.findByEmail(createRequest.getEmail())).thenReturn(Optional.of(testCustomer));

        // When & Then
        InvalidRequestException exception = assertThrows(
                InvalidRequestException.class,
                () -> customerService.createCustomer(createRequest)
        );

        assertEquals("Email already exists", exception.getMessage());
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void getCustomerById_ShouldReturnCustomer_WhenCustomerExists() {
        // Given
        UUID customerId = UUID.randomUUID();
        when(customerRepository.findById(customerId)).thenReturn(Optional.of(testCustomer));

        // When
        var result = customerService.getCustomerById(customerId);

        // Then
        assertNotNull(result);
        assertEquals(testCustomer.getId(), result.getId());
        assertEquals(testCustomer.getFullName(), result.getFullName());
    }

    @Test
    void getCustomerById_ShouldThrowException_WhenCustomerNotFound() {
        // Given
        UUID customerId = UUID.randomUUID();
        when(customerRepository.findById(customerId)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(RuntimeException.class, () -> customerService.getCustomerById(customerId));
    }
}