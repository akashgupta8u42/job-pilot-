package com.jobpilot.dto.match;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MatchAnalysisRequest(
        @NotNull(message = "Resume ID is required")
        UUID resumeId,

        @NotNull(message = "Job ID is required")
        UUID jobId
) {
}
