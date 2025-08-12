package com.banking.account.messaging.producer;

import com.banking.common.model.event.AccountCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String ACCOUNT_CREATED_TOPIC = "account-created";

    public void sendAccountCreatedEvent(AccountCreatedEvent event) {
        try {
            kafkaTemplate.send(ACCOUNT_CREATED_TOPIC, event.getId().toString(), event);
            log.info("Sent AccountCreated event for account ID: {}", event.getId());
        } catch (Exception e) {
            log.error("Failed to send AccountCreated event for account ID: {}", event.getId(), e);
        }
    }
}