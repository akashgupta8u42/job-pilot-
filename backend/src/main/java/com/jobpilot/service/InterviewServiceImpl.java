package com.jobpilot.service;

import com.jobpilot.dto.interview.CreateInterviewRequest;
import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.dto.interview.UpdateInterviewRequest;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Application;
import com.jobpilot.model.Interview;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InterviewServiceImpl implements InterviewService {

    private static final Logger log = LoggerFactory.getLogger(InterviewServiceImpl.class);

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final DashboardService dashboardService;

    @Override
    @Transactional
    public InterviewResponse createInterview(UUID applicationId, CreateInterviewRequest request, UserPrincipal currentUser) {
        log.info("Scheduling interview for application: {} by user: {}", applicationId, currentUser.getId());

        Application application = applicationRepository.findByIdAndUserId(applicationId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        InterviewType type = request.interviewType() != null ? request.interviewType() : InterviewType.TECHNICAL;
        Integer duration = request.durationMinutes() != null ? request.durationMinutes() : 60;

        Interview interview = Interview.builder()
                .application(application)
                .roundName(request.roundName())
                .interviewType(type)
                .scheduledAt(request.scheduledAt())
                .durationMinutes(duration)
                .interviewerNames(request.interviewerNames())
                .meetingLink(request.meetingLink())
                .notes(request.notes())
                .build();

        Interview savedInterview = interviewRepository.save(interview);
        dashboardService.evictDashboardCache(currentUser.getId());
        log.info("Scheduled interview round {} with id: {} for application: {}", request.roundName(), savedInterview.getId(), applicationId);
        return InterviewResponse.fromEntity(savedInterview);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewResponse> getInterviewsByApplication(UUID applicationId, UserPrincipal currentUser) {
        Application application = applicationRepository.findByIdAndUserId(applicationId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + applicationId));

        return interviewRepository.findByApplicationIdOrderByScheduledAtAsc(application.getId())
                .stream()
                .map(InterviewResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public InterviewResponse updateInterview(UUID interviewId, UpdateInterviewRequest request, UserPrincipal currentUser) {
        log.info("Updating interview: {} by user: {}", interviewId, currentUser.getId());

        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + interviewId));

        if (!interview.getApplication().getUser().getId().equals(currentUser.getId())) {
            throw new ResourceNotFoundException("Interview not found with id: " + interviewId);
        }

        interview.setRoundName(request.roundName());
        interview.setInterviewType(request.interviewType() != null ? request.interviewType() : InterviewType.TECHNICAL);
        interview.setScheduledAt(request.scheduledAt());
        interview.setDurationMinutes(request.durationMinutes() != null ? request.durationMinutes() : 60);
        interview.setInterviewerNames(request.interviewerNames());
        interview.setMeetingLink(request.meetingLink());
        interview.setNotes(request.notes());

        Interview savedInterview = interviewRepository.save(interview);
        dashboardService.evictDashboardCache(currentUser.getId());
        log.info("Updated interview round: {}", savedInterview.getId());
        return InterviewResponse.fromEntity(savedInterview);
    }

    @Override
    @Transactional
    public void deleteInterview(UUID interviewId, UserPrincipal currentUser) {
        log.info("Deleting interview: {} by user: {}", interviewId, currentUser.getId());

        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found with id: " + interviewId));

        if (!interview.getApplication().getUser().getId().equals(currentUser.getId())) {
            throw new ResourceNotFoundException("Interview not found with id: " + interviewId);
        }

        interviewRepository.delete(interview);
        dashboardService.evictDashboardCache(currentUser.getId());
        log.info("Deleted interview round: {}", interviewId);
    }
}
