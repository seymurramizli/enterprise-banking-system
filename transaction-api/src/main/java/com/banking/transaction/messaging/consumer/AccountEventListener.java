package com.banking.transaction.messaging.consumer;

import com.banking.common.model.event.AccountCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountEventListener {

    @KafkaListener(topics = "account-created", groupId = "transaction-service-group")
    public void handleAccountCreated(AccountCreatedEvent event) {
        log.info("Received AccountCreated event for account ID: {}", event.getId());
        try {
            // Process the event - e.g., update local cache of account information
            log.info("Processed AccountCreated event for account: {}", event.getAccountNumber());
        } catch (Exception e) {
            log.error("Error processing AccountCreated event for account ID: {}", event.getId(), e);
        }
    }
}