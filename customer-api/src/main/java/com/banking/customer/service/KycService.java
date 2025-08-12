package com.banking.customer.service;

import com.banking.common.enums.KycStatus;
import com.banking.common.model.Customer;
import com.banking.customer.messaging.producer.CustomerEventProducer;
import com.banking.common.model.event.CustomerStatusUpdatedEvent;
import com.banking.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KycService {

    private final CustomerRepository customerRepository;
    private final CustomerNotificationService notificationService;
    private final CustomerEventProducer eventProducer;

    @Async
    public void startKycVerification(Customer customer) {
        log.info("Starting KYC verification for customer: {}", customer.getEmail());

        // Simulate async KYC process
        try {
            // Simulate processing time (2-5 seconds)
            Thread.sleep(2000 + (int)(Math.random() * 3000));

            // Randomly approve or reject for demo purposes
            // In real implementation, this would be based on actual KYC checks
            boolean approved = Math.random() > 0.2; // 80% approval rate

            if (approved) {
                handleKycVerificationResult(customer.getId(), KycStatus.VERIFIED);
            } else {
                handleKycVerificationResult(customer.getId(), KycStatus.REJECTED);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("KYC verification interrupted for customer: {}", customer.getEmail());
            // Handle error appropriately
        } catch (Exception e) {
            log.error("Error during KYC verification for customer: {}", customer.getEmail(), e);
            // Handle error appropriately
        }
    }

    @Transactional
    public void handleKycVerificationResult(UUID customerId, KycStatus status) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found: " + customerId));

        // Update customer's KYC status
        customer.setKycStatus(status);
        Customer updatedCustomer = customerRepository.save(customer);

        // Send appropriate notification
        if (status == KycStatus.VERIFIED) {
            notificationService.sendKycStatusUpdateEmail(updatedCustomer);
            log.info("Customer {} KYC verified successfully", updatedCustomer.getEmail());
        } else if (status == KycStatus.REJECTED) {
            notificationService.sendKycRejectionEmail(updatedCustomer);
            log.info("Customer {} KYC rejected", updatedCustomer.getEmail());
        }

        // Publish event for other services
        CustomerStatusUpdatedEvent event = new CustomerStatusUpdatedEvent();
        event.setCustomerId(updatedCustomer.getId());
        event.setKycStatus(status);
        eventProducer.sendCustomerStatusUpdatedEvent(event);
    }
}