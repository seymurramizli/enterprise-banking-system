package com.banking.common.dto;

import lombok.Builder;
import lombok.Data;
import java.time.ZonedDateTime;
import java.util.Map;

@Data
@Builder
public class ErrorResponse {
    private int status;
    private String title;
    private String message;
    private ZonedDateTime timestamp;
    private Map<String, String> errors;
}