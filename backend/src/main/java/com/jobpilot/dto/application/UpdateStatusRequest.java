package com.jobpilot.dto.application;

import com.jobpilot.model.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record UpdateStatusRequest(
        @NotNull(message = "New application status is required")
        ApplicationStatus status,

        String note,

        OffsetDateTime eventDate
) {
}
