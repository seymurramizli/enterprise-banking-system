package com.banking.common.dto;

import com.banking.common.enums.CustomerStatus;
import com.banking.common.enums.KycStatus;
import lombok.Data;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class CustomerDto {
    private UUID id;
    private String fullName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;
    private CustomerStatus status;
    private KycStatus kycStatus;
}