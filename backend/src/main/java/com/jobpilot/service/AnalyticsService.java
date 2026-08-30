package com.jobpilot.service;

import com.jobpilot.dto.analytics.FunnelStatsResponse;
import com.jobpilot.dto.analytics.SkillAnalyticsResponse;
import com.jobpilot.dto.analytics.VelocityResponse;
import com.jobpilot.security.UserPrincipal;

public interface AnalyticsService {

    FunnelStatsResponse getFunnelStats(UserPrincipal currentUser);

    SkillAnalyticsResponse getSkillAnalytics(UserPrincipal currentUser);

    VelocityResponse getVelocityStats(UserPrincipal currentUser, String timeframe);
}
