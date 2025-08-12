package com.banking.transaction.service;

import com.banking.common.enums.Currency;
import com.banking.common.integration.fx.FxRateResponse;
import com.banking.common.integration.fx.FxService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Random;

@Service
public class MockFxService implements FxService {

    // Base rates against AZN for simplicity in mock
    private static final Map<Currency, BigDecimal> BASE_RATES = Map.of(
            Currency.AZN, BigDecimal.ONE,
            Currency.USD, new BigDecimal("1.70"),
            Currency.EUR, new BigDecimal("1.85"),
            Currency.GBP, new BigDecimal("2.10"),
            Currency.RUB, new BigDecimal("0.019")
    );

    private final Random random = new Random();

    @Override
    public FxRateResponse getRate(Currency from, Currency to) {
        if (from == to) {
            return new FxRateResponse(BigDecimal.ONE, BigDecimal.ONE);
        }

        BigDecimal fromRate = BASE_RATES.get(from);
        BigDecimal toRate = BASE_RATES.get(to);

        if (fromRate == null || toRate == null) {
            throw new IllegalArgumentException("Unsupported currency pair: " + from + " to " + to);
        }

        // Calculate cross rate
        BigDecimal crossRate = toRate.divide(fromRate, 8, RoundingMode.HALF_UP);

        // Apply a small random fluctuation for realism in mock
        double fluctuation = 1.0 + (random.nextDouble() - 0.5) * 0.02; // +/- 1%
        BigDecimal fluctuatedRate = crossRate.multiply(BigDecimal.valueOf(fluctuation))
                .setScale(8, RoundingMode.HALF_UP);

        // Apply internal spread (e.g., 1.5% FX fee)
        BigDecimal rateWithFee = fluctuatedRate.multiply(new BigDecimal("0.985")) // 1.5% fee
                .setScale(8, RoundingMode.HALF_UP);

        return new FxRateResponse(fluctuatedRate, rateWithFee);
    }
}