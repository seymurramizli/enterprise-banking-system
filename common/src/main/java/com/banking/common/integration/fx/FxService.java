package com.banking.common.integration.fx;

import com.banking.common.enums.Currency;

public interface FxService {
    FxRateResponse getRate(Currency from, Currency to);
}