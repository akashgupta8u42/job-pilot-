package com.jobpilot.dto.ai;

import java.util.List;

public record JobRequirementsResult(
        String title,
        List<String> requiredSkills,
        List<String> niceToHaveSkills,
        String experienceLevel,
        List<String> responsibilities,
        List<String> qualifications
) {
    public JobRequirementsResult {
        title = title != null ? title : "";
        requiredSkills = requiredSkills != null ? List.copyOf(requiredSkills) : List.of();
        niceToHaveSkills = niceToHaveSkills != null ? List.copyOf(niceToHaveSkills) : List.of();
        experienceLevel = experienceLevel != null ? experienceLevel : "";
        responsibilities = responsibilities != null ? List.copyOf(responsibilities) : List.of();
        qualifications = qualifications != null ? List.copyOf(qualifications) : List.of();
    }
}
