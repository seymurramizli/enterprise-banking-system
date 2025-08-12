package com.banking.common.integration.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(name = "app.email.mock", havingValue = "true", matchIfMissing = true)
public class MockEmailService implements EmailService {

    @Override
    public void sendEmail(String to, String subject, String content) {
        log.info("MOCK EMAIL SENT - To: {}, Subject: {}, Content: {}", to, subject, content);
    }
}