package com.banking.common.integration.fx;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FxRateResponse {
    private BigDecimal rate;
    private BigDecimal rateWithFee;
}