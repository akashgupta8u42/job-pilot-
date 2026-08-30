package com.jobpilot.dto.ai;

import java.util.List;

public record SkillsDto(
        List<String> languages,
        List<String> frameworks,
        List<String> databases,
        List<String> toolsAndCloud
) {
    public SkillsDto {
        languages = languages != null ? List.copyOf(languages) : List.of();
        frameworks = frameworks != null ? List.copyOf(frameworks) : List.of();
        databases = databases != null ? List.copyOf(databases) : List.of();
        toolsAndCloud = toolsAndCloud != null ? List.copyOf(toolsAndCloud) : List.of();
    }

    public static SkillsDto empty() {
        return new SkillsDto(List.of(), List.of(), List.of(), List.of());
    }
}
