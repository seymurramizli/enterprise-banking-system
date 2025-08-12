package com.banking.common.integration.email;

public interface EmailService {
    void sendEmail(String to, String subject, String content);
}