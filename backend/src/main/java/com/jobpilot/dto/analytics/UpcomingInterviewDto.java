package com.jobpilot.dto.analytics;

import com.jobpilot.model.Interview;
import com.jobpilot.model.enums.InterviewType;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UpcomingInterviewDto(
        UUID id,
        UUID applicationId,
        String jobTitle,
        String company,
        String roundName,
        InterviewType interviewType,
        OffsetDateTime scheduledAt,
        Integer durationMinutes,
        String meetingLink
) {
    public static UpcomingInterviewDto fromEntity(Interview interview) {
        return new UpcomingInterviewDto(
                interview.getId(),
                interview.getApplication() != null ? interview.getApplication().getId() : null,
                interview.getApplication() != null && interview.getApplication().getJob() != null
                        ? interview.getApplication().getJob().getTitle() : null,
                interview.getApplication() != null && interview.getApplication().getJob() != null
                        ? interview.getApplication().getJob().getCompany() : null,
                interview.getRoundName(),
                interview.getInterviewType(),
                interview.getScheduledAt(),
                interview.getDurationMinutes(),
                interview.getMeetingLink()
        );
    }
}
