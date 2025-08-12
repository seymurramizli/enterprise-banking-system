package com.banking.common.model.event;

import com.banking.common.enums.KycStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
public class CustomerStatusUpdatedEvent {
    private UUID customerId;
    private KycStatus kycStatus;
}
