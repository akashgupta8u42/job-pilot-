package com.jobpilot.dto.job;

import com.jobpilot.model.Job;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.WorkMode;

import java.time.OffsetDateTime;
import java.util.UUID;

public record JobResponse(
        UUID id,
        UUID userId,
        String title,
        String company,
        String location,
        EmploymentType employmentType,
        WorkMode workMode,
        String salaryRange,
        String jobUrl,
        String rawDescription,
        String parsedSkills,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static JobResponse fromEntity(Job job) {
        return new JobResponse(
                job.getId(),
                job.getUser() != null ? job.getUser().getId() : null,
                job.getTitle(),
                job.getCompany(),
                job.getLocation(),
                job.getEmploymentType(),
                job.getWorkMode(),
                job.getSalaryRange(),
                job.getJobUrl(),
                job.getRawDescription(),
                job.getParsedSkills(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
