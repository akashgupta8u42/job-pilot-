package com.jobpilot.dto.match;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.model.ResumeJobMatch;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record MatchDetailResponse(
        UUID id,
        UUID resumeId,
        UUID jobId,
        Integer matchScore,
        String matchGrade,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> suggestions,
        Integer experienceRelevanceScore,
        Integer skillScore,
        OffsetDateTime createdAt
) {
    public MatchDetailResponse {
        matchedSkills = matchedSkills != null ? List.copyOf(matchedSkills) : List.of();
        missingSkills = missingSkills != null ? List.copyOf(missingSkills) : List.of();
        suggestions = suggestions != null ? List.copyOf(suggestions) : List.of();
    }

    public static MatchDetailResponse fromEntity(ResumeJobMatch match, ObjectMapper objectMapper, String matchGrade, Integer experienceRelevanceScore, Integer skillScore) {
        List<String> matched = parseJsonList(match.getMatchedSkills(), objectMapper);
        List<String> missing = parseJsonList(match.getMissingSkills(), objectMapper);
        List<String> sugg = parseJsonList(match.getSuggestions(), objectMapper);

        String grade = matchGrade != null ? matchGrade : determineGrade(match.getMatchScore());

        return new MatchDetailResponse(
                match.getId(),
                match.getResume() != null ? match.getResume().getId() : null,
                match.getJob() != null ? match.getJob().getId() : null,
                match.getMatchScore(),
                grade,
                matched,
                missing,
                sugg,
                experienceRelevanceScore != null ? experienceRelevanceScore : match.getMatchScore(),
                skillScore != null ? skillScore : match.getMatchScore(),
                match.getCreatedAt()
        );
    }

    public static MatchDetailResponse fromEntity(ResumeJobMatch match, ObjectMapper objectMapper) {
        return fromEntity(match, objectMapper, null, null, null);
    }

    private static List<String> parseJsonList(String json, ObjectMapper objectMapper) {
        if (json == null || json.isBlank() || json.equals("[]")) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    public static String determineGrade(Integer score) {
        if (score == null) return "UNKNOWN";
        if (score >= 85) return "EXCELLENT";
        if (score >= 70) return "STRONG";
        if (score >= 50) return "MODERATE";
        return "WEAK";
    }
}
