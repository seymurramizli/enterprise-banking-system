package com.banking.customer;

import com.banking.CustomerApiApplication;
import com.banking.common.dto.CreateCustomerRequest;
import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import com.banking.customer.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.util.TestPropertyValues;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.ContextConfiguration;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = CustomerApiApplication.class)
@Testcontainers
@ContextConfiguration(initializers = {CustomerServiceIntegrationTest.Initializer.class})
class CustomerServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgresqlContainer = new PostgreSQLContainer<>("postgres:14")
            .withDatabaseName("customer_test")
            .withUsername("test")
            .withPassword("test");

    static class Initializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        public void initialize(ConfigurableApplicationContext configurableApplicationContext) {
            TestPropertyValues.of(
                    "spring.datasource.url=" + postgresqlContainer.getJdbcUrl(),
                    "spring.datasource.username=" + postgresqlContainer.getUsername(),
                    "spring.datasource.password=" + postgresqlContainer.getPassword()
            ).applyTo(configurableApplicationContext.getEnvironment());
        }
    }

    @Autowired
    private CustomerRepository customerRepository;

    @Test
    void shouldSaveAndRetrieveCustomer() {
        // Given
        var request = new CreateCustomerRequest();
        request.setFullName("Integration Test User");
        request.setEmail("integration@test.com");
        request.setPhoneNumber("+994123456789");
        request.setDateOfBirth(LocalDate.of(1985, 5, 15));

        // When
        var customer = com.banking.common.model.Customer.builder()
                .fullName(request.getFullName())
                .email(request.getEmail())
                .phoneNumber(request.getPhoneNumber())
                .dateOfBirth(request.getDateOfBirth())
                .status(CustomerStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .build();

        var savedCustomer = customerRepository.save(customer);

        // Then
        assertNotNull(savedCustomer.getId());
        assertEquals("Integration Test User", savedCustomer.getFullName());
        assertEquals(CustomerStatus.ACTIVE, savedCustomer.getStatus());
        assertEquals(KycStatus.PENDING, savedCustomer.getKycStatus());

        // Test retrieval
        var retrievedCustomer = customerRepository.findById(savedCustomer.getId());
        assertTrue(retrievedCustomer.isPresent());
        assertEquals(savedCustomer.getId(), retrievedCustomer.get().getId());
    }

    @Test
    void shouldEnforceEmailUniqueness() {
        // Given
        var customer1 = com.banking.common.model.Customer.builder()
                .fullName("User One")
                .email("unique@test.com")
                .phoneNumber("+994123456789")
                .dateOfBirth(LocalDate.of(1985, 5, 15))
                .status(CustomerStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .build();

        var customer2 = com.banking.common.model.Customer.builder()
                .fullName("User Two")
                .email("unique@test.com") // Same email
                .phoneNumber("+994129876543")
                .dateOfBirth(LocalDate.of(1990, 10, 20))
                .status(CustomerStatus.ACTIVE)
                .kycStatus(KycStatus.PENDING)
                .build();

        // When & Then
        customerRepository.save(customer1);

        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> customerRepository.save(customer2));
    }
}