package com.jobpilot.service;

import com.jobpilot.dto.match.MatchAnalysisRequest;
import com.jobpilot.dto.match.MatchDetailResponse;
import com.jobpilot.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

public interface MatchingService {
    MatchDetailResponse analyzeMatch(MatchAnalysisRequest request, UserPrincipal currentUser);
    List<MatchDetailResponse> getMatches(UUID resumeId, UUID jobId, UserPrincipal currentUser);
    MatchDetailResponse getMatchById(UUID id, UserPrincipal currentUser);
}
