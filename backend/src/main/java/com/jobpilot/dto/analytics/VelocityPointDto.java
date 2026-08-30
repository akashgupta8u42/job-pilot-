package com.jobpilot.dto.analytics;

import java.time.LocalDate;

public record VelocityPointDto(
        String period,
        String label,
        long applicationCount,
        LocalDate startDate,
        LocalDate endDate
) {
}
