package com.jobpilot.dto.analytics;

import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.enums.ApplicationStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record RecentActivityDto(
        UUID id,
        UUID applicationId,
        String jobTitle,
        String company,
        ApplicationStatus previousStatus,
        ApplicationStatus newStatus,
        String note,
        OffsetDateTime eventDate
) {
    public static RecentActivityDto fromEntity(ApplicationTimeline timeline) {
        return new RecentActivityDto(
                timeline.getId(),
                timeline.getApplication() != null ? timeline.getApplication().getId() : null,
                timeline.getApplication() != null && timeline.getApplication().getJob() != null
                        ? timeline.getApplication().getJob().getTitle() : null,
                timeline.getApplication() != null && timeline.getApplication().getJob() != null
                        ? timeline.getApplication().getJob().getCompany() : null,
                timeline.getPreviousStatus(),
                timeline.getNewStatus(),
                timeline.getNote(),
                timeline.getEventDate()
        );
    }
}
