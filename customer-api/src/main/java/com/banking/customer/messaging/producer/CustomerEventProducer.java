package com.banking.customer.messaging.producer;

import com.banking.common.model.event.CustomerCreatedEvent;
import com.banking.common.model.event.CustomerStatusUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String CUSTOMER_CREATED_TOPIC = "customer-created";
    private static final String CUSTOMER_STATUS_UPDATED_TOPIC = "customer-status-updated";

    public void sendCustomerCreatedEvent(CustomerCreatedEvent event) {
        try {
            kafkaTemplate.send(CUSTOMER_CREATED_TOPIC, event.getId().toString(), event);
            log.info("Sent CustomerCreated event for customer ID: {}", event.getId());
        } catch (Exception e) {
            log.error("Failed to send CustomerCreated event for customer ID: {}", event.getId(), e);
        }
    }

    public void sendCustomerStatusUpdatedEvent(CustomerStatusUpdatedEvent event) {
        try {
            kafkaTemplate.send(CUSTOMER_STATUS_UPDATED_TOPIC, event.getCustomerId().toString(), event);
            log.info("Sent CustomerStatusUpdated event for customer ID: {}", event.getCustomerId());
        } catch (Exception e) {
            log.error("Failed to send CustomerStatusUpdated event for customer ID: {}", event.getCustomerId(), e);
        }
    }
}