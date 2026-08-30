package com.jobpilot.dto.application;

import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.enums.ApplicationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record TimelineEventResponse(
        UUID id,
        UUID applicationId,
        ApplicationStatus previousStatus,
        ApplicationStatus newStatus,
        String note,
        OffsetDateTime eventDate,
        OffsetDateTime createdAt
) {
    public static TimelineEventResponse fromEntity(ApplicationTimeline timeline) {
        return new TimelineEventResponse(
                timeline.getId(),
                timeline.getApplication() != null ? timeline.getApplication().getId() : null,
                timeline.getPreviousStatus(),
                timeline.getNewStatus(),
                timeline.getNote(),
                timeline.getEventDate(),
                timeline.getCreatedAt()
        );
    }
}
