package com.jobpilot.dto.job;

import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateJobRequest(
        @NotBlank(message = "Job title is required")
        @Size(max = 255, message = "Job title cannot exceed 255 characters")
        String title,

        @NotBlank(message = "Company name is required")
        @Size(max = 255, message = "Company name cannot exceed 255 characters")
        String company,

        @Size(max = 255, message = "Location cannot exceed 255 characters")
        String location,

        EmploymentType employmentType,

        WorkMode workMode,

        @Size(max = 100, message = "Salary range cannot exceed 100 characters")
        String salaryRange,

        @Size(max = 500, message = "Job URL cannot exceed 500 characters")
        String jobUrl,

        @NotBlank(message = "Job description is required")
        String rawDescription
) {
    public CreateJobRequest {
        employmentType = employmentType != null ? employmentType : EmploymentType.FULL_TIME;
        workMode = workMode != null ? workMode : WorkMode.REMOTE;
    }
}
