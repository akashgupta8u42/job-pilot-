package com.jobpilot.dto.ai;

import java.util.List;

public record JobMatchResult(
        Integer overallScore,
        String matchGrade,
        List<String> matchedSkills,
        List<String> missingSkills,
        Integer experienceRelevanceScore,
        Integer skillScore,
        List<String> tailoringSuggestions
) {
    public JobMatchResult {
        overallScore = overallScore != null ? overallScore : 0;
        matchGrade = matchGrade != null ? matchGrade : "UNKNOWN";
        matchedSkills = matchedSkills != null ? List.copyOf(matchedSkills) : List.of();
        missingSkills = missingSkills != null ? List.copyOf(missingSkills) : List.of();
        experienceRelevanceScore = experienceRelevanceScore != null ? experienceRelevanceScore : 0;
        skillScore = skillScore != null ? skillScore : 0;
        tailoringSuggestions = tailoringSuggestions != null ? List.copyOf(tailoringSuggestions) : List.of();
    }
}
