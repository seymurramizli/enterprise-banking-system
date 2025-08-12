package com.banking.transaction.messaging.producer;

import com.banking.common.model.event.TransferCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private static final String TRANSFER_COMPLETED_TOPIC = "transfer-completed";

    public void sendTransferCompletedEvent(TransferCompletedEvent event) {
        try {
            kafkaTemplate.send(TRANSFER_COMPLETED_TOPIC, event.getTransactionId().toString(), event);
            log.info("Sent TransferCompleted event for transaction ID: {}", event.getTransactionId());
        } catch (Exception e) {
            log.error("Failed to send TransferCompleted event for transaction ID: {}", event.getTransactionId(), e);
        }
    }
}