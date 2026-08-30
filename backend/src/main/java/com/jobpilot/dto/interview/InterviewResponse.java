package com.jobpilot.dto.interview;

import com.jobpilot.model.Interview;
import com.jobpilot.model.enums.InterviewType;

import java.time.OffsetDateTime;
import java.util.UUID;

public record InterviewResponse(
        UUID id,
        UUID applicationId,
        String roundName,
        InterviewType interviewType,
        OffsetDateTime scheduledAt,
        Integer durationMinutes,
        String interviewerNames,
        String meetingLink,
        String notes,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static InterviewResponse fromEntity(Interview interview) {
        return new InterviewResponse(
                interview.getId(),
                interview.getApplication() != null ? interview.getApplication().getId() : null,
                interview.getRoundName(),
                interview.getInterviewType(),
                interview.getScheduledAt(),
                interview.getDurationMinutes(),
                interview.getInterviewerNames(),
                interview.getMeetingLink(),
                interview.getNotes(),
                interview.getCreatedAt(),
                interview.getUpdatedAt()
        );
    }
}
