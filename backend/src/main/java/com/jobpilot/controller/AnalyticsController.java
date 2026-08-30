package com.jobpilot.controller;

import com.jobpilot.dto.analytics.FunnelStatsResponse;
import com.jobpilot.dto.analytics.SkillAnalyticsResponse;
import com.jobpilot.dto.analytics.VelocityResponse;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/funnel")
    public ResponseEntity<FunnelStatsResponse> getFunnelStats(
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        FunnelStatsResponse response = analyticsService.getFunnelStats(currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/skills")
    public ResponseEntity<SkillAnalyticsResponse> getSkillAnalytics(
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        SkillAnalyticsResponse response = analyticsService.getSkillAnalytics(currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/velocity")
    public ResponseEntity<VelocityResponse> getVelocityStats(
            @RequestParam(required = false, defaultValue = "weekly") String timeframe,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        VelocityResponse response = analyticsService.getVelocityStats(currentUser, timeframe);
        return ResponseEntity.ok(response);
    }
}
