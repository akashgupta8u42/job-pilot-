package com.jobpilot.dto.analytics;

import java.util.List;

public record SkillAnalyticsResponse(
        int totalJobsAnalyzed,
        int totalUniqueSkills,
        int matchedSkillsCount,
        int missingSkillsCount,
        List<SkillDemandDto> topDemandedSkills
) {
}
