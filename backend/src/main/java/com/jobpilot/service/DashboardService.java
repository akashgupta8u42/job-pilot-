package com.jobpilot.service;

import com.jobpilot.dto.analytics.DashboardSummaryResponse;
import com.jobpilot.security.UserPrincipal;

import java.util.UUID;

public interface DashboardService {

    DashboardSummaryResponse getDashboardSummary(UserPrincipal currentUser);

    void evictDashboardCache(UUID userId);
}
