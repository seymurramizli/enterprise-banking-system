package com.banking.common.model.event;

import com.banking.common.enums.KycStatus;
import lombok.Data;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class CustomerCreatedEvent {
    private UUID id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private KycStatus kycStatus;
}