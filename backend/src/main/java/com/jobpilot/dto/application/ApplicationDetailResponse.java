package com.jobpilot.dto.application;

import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.dto.job.JobResponse;
import com.jobpilot.model.Application;
import com.jobpilot.model.enums.ApplicationStatus;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ApplicationDetailResponse(
        UUID id,
        UUID userId,
        JobResponse job,
        UUID resumeId,
        ApplicationStatus status,
        LocalDate appliedDate,
        String salaryOffered,
        String notes,
        List<TimelineEventResponse> timeline,
        List<InterviewResponse> interviews,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ApplicationDetailResponse fromEntity(
            Application app,
            List<TimelineEventResponse> timeline,
            List<InterviewResponse> interviews
    ) {
        return new ApplicationDetailResponse(
                app.getId(),
                app.getUser() != null ? app.getUser().getId() : null,
                app.getJob() != null ? JobResponse.fromEntity(app.getJob()) : null,
                app.getResume() != null ? app.getResume().getId() : null,
                app.getStatus(),
                app.getAppliedDate(),
                app.getSalaryOffered(),
                app.getNotes(),
                timeline != null ? List.copyOf(timeline) : List.of(),
                interviews != null ? List.copyOf(interviews) : List.of(),
                app.getCreatedAt(),
                app.getUpdatedAt()
        );
    }
}
