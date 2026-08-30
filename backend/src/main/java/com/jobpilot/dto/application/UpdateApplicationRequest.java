package com.jobpilot.dto.application;

import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateApplicationRequest(
        LocalDate appliedDate,

        @Size(max = 100, message = "Salary offered cannot exceed 100 characters")
        String salaryOffered,

        String notes
) {
}
