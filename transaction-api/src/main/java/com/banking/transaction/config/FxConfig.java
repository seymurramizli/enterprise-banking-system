package com.banking.transaction.config;

import com.banking.common.integration.fx.FxService;
import com.banking.transaction.service.MockFxService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

//@Configuration
public class FxConfig {

    @Bean
    @ConditionalOnProperty(name = "fx.service.mock", havingValue = "true", matchIfMissing = true)
    public FxService mockFxService() {
        return new MockFxService();
    }
}