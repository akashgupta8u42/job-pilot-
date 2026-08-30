package com.jobpilot.dto.analytics;

import java.util.List;

public record DashboardSummaryResponse(
        long totalApplications,
        long activeApplications,
        long activeInterviews,
        long offersReceived,
        int averageMatchScore,
        List<UpcomingInterviewDto> upcomingInterviews,
        List<RecentActivityDto> recentActivity
) {
}
