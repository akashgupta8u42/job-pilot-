package com.jobpilot.dto.error;

public record FieldErrorDto(
        String field,
        String message
) {}
