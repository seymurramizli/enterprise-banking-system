package com.banking.transaction;

import com.banking.TransactionApiApplication;
import com.banking.common.enums.Currency;
import com.banking.transaction.repository.TransactionRepository;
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

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = TransactionApiApplication.class)
@Testcontainers
@ContextConfiguration(initializers = {TransactionServiceIntegrationTest.Initializer.class})
class TransactionServiceIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgresqlContainer = new PostgreSQLContainer<>("postgres:14")
            .withDatabaseName("transaction_test")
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
    private TransactionRepository transactionRepository;

    @Test
    void shouldSaveAndRetrieveTransaction() {
        // Given
        var transaction = com.banking.common.model.Transaction.builder()
                .fromAccountId(UUID.randomUUID())
                .toAccountId(UUID.randomUUID())
                .amount(new BigDecimal("100.00"))
                .currency(Currency.AZN)
                .transactionType(com.banking.common.enums.TransactionType.TRANSFER)
                .transactionDate(ZonedDateTime.now())
                .status(com.banking.common.enums.TransactionStatus.SUCCESS)
                .build();

        // When
        var savedTransaction = transactionRepository.save(transaction);

        // Then
        assertNotNull(savedTransaction.getId());
        assertEquals(new BigDecimal("100.00"), savedTransaction.getAmount());
        assertEquals(Currency.AZN, savedTransaction.getCurrency());
        assertEquals(com.banking.common.enums.TransactionStatus.SUCCESS, savedTransaction.getStatus());

        // Test retrieval
        var retrievedTransaction = transactionRepository.findById(savedTransaction.getId());
        assertTrue(retrievedTransaction.isPresent());
        assertEquals(savedTransaction.getId(), retrievedTransaction.get().getId());
    }

    @Test
    void shouldCalculateDailyTransactionSum() {
        // Given
        UUID accountId = UUID.randomUUID();
        ZonedDateTime today = ZonedDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);

        var transaction1 = com.banking.common.model.Transaction.builder()
                .fromAccountId(accountId)
                .toAccountId(UUID.randomUUID())
                .amount(new BigDecimal("50.00"))
                .currency(Currency.AZN)
                .transactionType(com.banking.common.enums.TransactionType.TRANSFER)
                .transactionDate(ZonedDateTime.now())
                .status(com.banking.common.enums.TransactionStatus.SUCCESS)
                .build();

        var transaction2 = com.banking.common.model.Transaction.builder()
                .fromAccountId(accountId)
                .toAccountId(UUID.randomUUID())
                .amount(new BigDecimal("75.00"))
                .currency(Currency.AZN)
                .transactionType(com.banking.common.enums.TransactionType.TRANSFER)
                .transactionDate(ZonedDateTime.now())
                .status(com.banking.common.enums.TransactionStatus.SUCCESS)
                .build();

        // When
        transactionRepository.save(transaction1);
        transactionRepository.save(transaction2);

        BigDecimal sum = transactionRepository.sumAmountsForAccountToday(accountId, Currency.AZN, today);

        // Then
        assertEquals(0, new BigDecimal("125.00").compareTo(sum));
    }
}