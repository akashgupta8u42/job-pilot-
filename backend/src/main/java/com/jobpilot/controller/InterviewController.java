package com.jobpilot.controller;

import com.jobpilot.dto.interview.CreateInterviewRequest;
import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.dto.interview.UpdateInterviewRequest;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.InterviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/api/v1/applications/{appId}/interviews")
    public ResponseEntity<InterviewResponse> createInterview(
            @PathVariable UUID appId,
            @Valid @RequestBody CreateInterviewRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        InterviewResponse response = interviewService.createInterview(appId, request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/api/v1/applications/{appId}/interviews")
    public ResponseEntity<List<InterviewResponse>> getInterviewsByApplication(
            @PathVariable UUID appId,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        List<InterviewResponse> response = interviewService.getInterviewsByApplication(appId, currentUser);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/api/v1/interviews/{interviewId}")
    public ResponseEntity<InterviewResponse> updateInterview(
            @PathVariable UUID interviewId,
            @Valid @RequestBody UpdateInterviewRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        InterviewResponse response = interviewService.updateInterview(interviewId, request, currentUser);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/api/v1/interviews/{interviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteInterview(
            @PathVariable UUID interviewId,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        interviewService.deleteInterview(interviewId, currentUser);
        return ResponseEntity.noContent().build();
    }
}
