package com.jobpilot.service;

import com.jobpilot.dto.interview.CreateInterviewRequest;
import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.dto.interview.UpdateInterviewRequest;
import com.jobpilot.security.UserPrincipal;

import java.util.List;
import java.util.UUID;

public interface InterviewService {

    InterviewResponse createInterview(UUID applicationId, CreateInterviewRequest request, UserPrincipal currentUser);

    List<InterviewResponse> getInterviewsByApplication(UUID applicationId, UserPrincipal currentUser);

    InterviewResponse updateInterview(UUID interviewId, UpdateInterviewRequest request, UserPrincipal currentUser);

    void deleteInterview(UUID interviewId, UserPrincipal currentUser);
}
