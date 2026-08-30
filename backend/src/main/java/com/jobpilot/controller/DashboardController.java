package com.jobpilot.controller;

import com.jobpilot.dto.analytics.DashboardSummaryResponse;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryResponse> getDashboardSummary(
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        DashboardSummaryResponse response = dashboardService.getDashboardSummary(currentUser);
        return ResponseEntity.ok(response);
    }
}
