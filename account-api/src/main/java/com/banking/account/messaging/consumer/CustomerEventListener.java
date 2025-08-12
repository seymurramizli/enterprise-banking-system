package com.banking.account.messaging.consumer;

import com.banking.common.model.event.CustomerCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerEventListener {

    @KafkaListener(topics = "customer-created", groupId = "account-service-group")
    public void handleCustomerCreated(CustomerCreatedEvent event) {
        log.info("Received CustomerCreated event for customer ID: {}", event.getId());
        try {
            // Process the event - e.g., create a default account for verified customers
            log.info("Processed CustomerCreated event for customer: {}", event.getFullName());
        } catch (Exception e) {
            log.error("Error processing CustomerCreated event for customer ID: {}", event.getId(), e);
        }
    }
}