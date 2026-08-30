package com.jobpilot.dto.analytics;

public record SkillDemandDto(
        String skillName,
        int jobCount,
        double demandPercentage,
        boolean inPrimaryResume
) {
}
