package com.jobpilot.controller;

import com.jobpilot.dto.match.MatchAnalysisRequest;
import com.jobpilot.dto.match.MatchDetailResponse;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.MatchingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/matches")
@RequiredArgsConstructor
@Tag(name = "Matches", description = "Endpoints for hybrid resume-to-job matching, skill-gap analysis, and score retrieval")
@SecurityRequirement(name = "Bearer Authentication")
public class MatchController {

    private final MatchingService matchingService;

    @PostMapping("/analyze")
    @Operation(summary = "Analyze resume-to-job match", description = "Executes hybrid matching algorithm combining 50% deterministic skill overlap, 35% AI context analysis, and 15% seniority fit, persisting the result.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Match analysis completed successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume or Job not found")
    })
    public ResponseEntity<MatchDetailResponse> analyzeMatch(
            @Valid @RequestBody MatchAnalysisRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        MatchDetailResponse response = matchingService.analyzeMatch(request, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @Operation(summary = "List match history", description = "Retrieves match analysis history for the authenticated user, optionally filtered by resumeId or jobId.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Match history retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Filtered resume or job not found")
    })
    public ResponseEntity<List<MatchDetailResponse>> getMatches(
            @Parameter(description = "Filter matches by resume ID")
            @RequestParam(name = "resumeId", required = false) UUID resumeId,
            @Parameter(description = "Filter matches by job ID")
            @RequestParam(name = "jobId", required = false) UUID jobId,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        List<MatchDetailResponse> response = matchingService.getMatches(resumeId, jobId, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get match result by ID", description = "Retrieves a specific match analysis result by its UUID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Match result retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Match result not found")
    })
    public ResponseEntity<MatchDetailResponse> getMatchById(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        MatchDetailResponse response = matchingService.getMatchById(id, currentUser);
        return ResponseEntity.ok(response);
    }
}
