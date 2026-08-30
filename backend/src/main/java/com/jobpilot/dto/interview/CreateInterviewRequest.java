package com.jobpilot.dto.interview;

import com.jobpilot.model.enums.InterviewType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public record CreateInterviewRequest(
        @NotBlank(message = "Round name is required")
        @Size(max = 100, message = "Round name cannot exceed 100 characters")
        String roundName,

        InterviewType interviewType,

        @NotNull(message = "Scheduled timestamp is required")
        OffsetDateTime scheduledAt,

        @Min(value = 1, message = "Duration must be at least 1 minute")
        @Max(value = 480, message = "Duration cannot exceed 480 minutes (8 hours)")
        Integer durationMinutes,

        @Size(max = 255, message = "Interviewer names cannot exceed 255 characters")
        String interviewerNames,

        @Size(max = 500, message = "Meeting link cannot exceed 500 characters")
        String meetingLink,

        String notes
) {
    public CreateInterviewRequest {
        interviewType = interviewType != null ? interviewType : InterviewType.TECHNICAL;
        durationMinutes = durationMinutes != null ? durationMinutes : 60;
    }
}
