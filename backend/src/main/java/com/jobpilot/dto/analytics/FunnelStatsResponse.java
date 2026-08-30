package com.jobpilot.dto.analytics;

import com.jobpilot.model.enums.ApplicationStatus;

import java.util.Map;

public record FunnelStatsResponse(
        long totalApplications,
        long appliedCount,
        long screeningCount,
        long interviewingCount,
        long offerCount,
        long acceptedCount,
        long rejectedCount,
        long withdrawnCount,
        double screeningRate,
        double interviewRate,
        double offerRate,
        double acceptanceRate,
        Map<ApplicationStatus, Long> stageBreakdown
) {
}
