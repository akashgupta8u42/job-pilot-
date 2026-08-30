package com.jobpilot.dto.analytics;

import java.util.List;

public record VelocityResponse(
        String timeframe,
        long totalSubmitted,
        double averagePerPeriod,
        double averageResponseTimeDays,
        List<VelocityPointDto> velocityPoints
) {
}
