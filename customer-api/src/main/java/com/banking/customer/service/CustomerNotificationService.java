package com.banking.customer.service;

import com.banking.common.integration.email.EmailService;
import com.banking.common.model.Customer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerNotificationService {

    private final EmailService emailService;

    @Async
    public void sendWelcomeEmail(Customer customer) {
        String subject = "Welcome to Our Bank!";
        String content = String.format(
                "Dear %s,\n\nWelcome to our banking system. Your registration is pending KYC verification.\n\nBest regards,\nThe Bank Team",
                customer.getFullName()
        );
        emailService.sendEmail(customer.getEmail(), subject, content);
    }

    @Async
    public void sendKycStatusUpdateEmail(Customer customer) {
        String subject = "KYC Status Update";
        String content = String.format(
                "Dear %s,\n\nYour KYC status has been updated to: %s.\n\nBest regards,\nThe Bank Team",
                customer.getFullName(), customer.getKycStatus()
        );
        emailService.sendEmail(customer.getEmail(), subject, content);
    }

    @Async
    public void sendKycRejectionEmail(Customer customer) {
        String subject = "KYC Application Rejected";
        String content = String.format(
                "Dear %s,\n\nWe regret to inform you that your KYC application has been rejected. Please contact support for more information.\n\nBest regards,\nThe Bank Team",
                customer.getFullName()
        );
        emailService.sendEmail(customer.getEmail(), subject, content);
    }
}