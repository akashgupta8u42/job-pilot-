package com.jobpilot.dto.application;

import com.jobpilot.model.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateApplicationRequest(
        @NotNull(message = "Job ID is required")
        UUID jobId,

        UUID resumeId,

        ApplicationStatus status,

        LocalDate appliedDate,

        @Size(max = 100, message = "Salary offered cannot exceed 100 characters")
        String salaryOffered,

        String notes
) {
    public CreateApplicationRequest {
        status = status != null ? status : ApplicationStatus.WISHLIST;
    }
}
