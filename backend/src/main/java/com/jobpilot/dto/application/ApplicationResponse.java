package com.jobpilot.dto.application;

import com.jobpilot.model.Application;
import com.jobpilot.model.enums.ApplicationStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        UUID userId,
        UUID jobId,
        String jobTitle,
        String company,
        UUID resumeId,
        ApplicationStatus status,
        LocalDate appliedDate,
        String salaryOffered,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ApplicationResponse fromEntity(Application app) {
        return new ApplicationResponse(
                app.getId(),
                app.getUser() != null ? app.getUser().getId() : null,
                app.getJob() != null ? app.getJob().getId() : null,
                app.getJob() != null ? app.getJob().getTitle() : null,
                app.getJob() != null ? app.getJob().getCompany() : null,
                app.getResume() != null ? app.getResume().getId() : null,
                app.getStatus(),
                app.getAppliedDate(),
                app.getSalaryOffered(),
                app.getNotes(),
                app.getCreatedAt(),
                app.getUpdatedAt()
        );
    }
}
