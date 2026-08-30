package com.jobpilot.dto.ai;

import java.util.List;

public record ResumeAnalysisResult(
        String summary,
        SkillsDto skills,
        List<String> experienceHighlights,
        List<String> strengths,
        List<String> improvementAreas
) {
    public ResumeAnalysisResult {
        summary = summary != null ? summary : "";
        skills = skills != null ? skills : SkillsDto.empty();
        experienceHighlights = experienceHighlights != null ? List.copyOf(experienceHighlights) : List.of();
        strengths = strengths != null ? List.copyOf(strengths) : List.of();
        improvementAreas = improvementAreas != null ? List.copyOf(improvementAreas) : List.of();
    }
}
