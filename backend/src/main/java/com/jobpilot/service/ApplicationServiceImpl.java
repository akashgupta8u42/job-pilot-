package com.jobpilot.service;

import com.jobpilot.dto.application.ApplicationDetailResponse;
import com.jobpilot.dto.application.ApplicationResponse;
import com.jobpilot.dto.application.CreateApplicationRequest;
import com.jobpilot.dto.application.TimelineEventResponse;
import com.jobpilot.dto.application.UpdateApplicationRequest;
import com.jobpilot.dto.application.UpdateStatusRequest;
import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.workflow.ApplicationStateMachine;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServiceImpl.class);

    private final ApplicationRepository applicationRepository;
    private final ApplicationTimelineRepository timelineRepository;
    private final InterviewRepository interviewRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final ApplicationStateMachine stateMachine;
    private final DashboardService dashboardService;

    @Override
    @Transactional
    public ApplicationResponse createApplication(CreateApplicationRequest request, UserPrincipal currentUser) {
        log.info("Creating application for user: {}, jobId: {}", currentUser.getId(), request.jobId());

        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        Job job = jobRepository.findByIdAndUserId(request.jobId(), currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + request.jobId()));

        Resume resume = null;
        if (request.resumeId() != null) {
            resume = resumeRepository.findByIdAndUserId(request.resumeId(), currentUser.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + request.resumeId()));
        }

        ApplicationStatus initialStatus = request.status() != null ? request.status() : ApplicationStatus.WISHLIST;

        LocalDate appliedDate = request.appliedDate();
        if (appliedDate == null && initialStatus == ApplicationStatus.APPLIED) {
            appliedDate = LocalDate.now();
        }

        Application application = Application.builder()
                .user(user)
                .job(job)
                .resume(resume)
                .status(initialStatus)
                .appliedDate(appliedDate)
                .salaryOffered(request.salaryOffered())
                .notes(request.notes())
                .build();

        Application savedApplication = applicationRepository.save(application);

        // Record initial timeline event
        String note = request.notes() != null && !request.notes().isBlank()
                ? request.notes()
                : "Application created with status " + initialStatus;

        ApplicationTimeline initialTimeline = ApplicationTimeline.builder()
                .application(savedApplication)
                .previousStatus(null)
                .newStatus(initialStatus)
                .note(note)
                .eventDate(OffsetDateTime.now())
                .build();

        timelineRepository.save(initialTimeline);

        dashboardService.evictDashboardCache(currentUser.getId());

        log.info("Created application with id: {} and initial status: {}", savedApplication.getId(), initialStatus);
        return ApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplications(UserPrincipal currentUser, ApplicationStatus status, Pageable pageable) {
        Page<Application> page;
        if (status != null) {
            page = applicationRepository.findByUserIdAndStatus(currentUser.getId(), status, pageable);
        } else {
            page = applicationRepository.findByUserId(currentUser.getId(), pageable);
        }
        return page.map(ApplicationResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationDetailResponse getApplicationById(UUID id, UserPrincipal currentUser) {
        Application application = applicationRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        List<TimelineEventResponse> timeline = timelineRepository.findByApplicationIdOrderByCreatedAtDesc(application.getId())
                .stream()
                .map(TimelineEventResponse::fromEntity)
                .toList();

        List<InterviewResponse> interviews = interviewRepository.findByApplicationIdOrderByScheduledAtAsc(application.getId())
                .stream()
                .map(InterviewResponse::fromEntity)
                .toList();

        return ApplicationDetailResponse.fromEntity(application, timeline, interviews);
    }

    @Override
    @Transactional
    public ApplicationResponse updateStatus(UUID id, UpdateStatusRequest request, UserPrincipal currentUser) {
        Application application = applicationRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        ApplicationStatus oldStatus = application.getStatus();
        ApplicationStatus newStatus = request.status();

        log.info("Transitioning application {} status from {} to {}", id, oldStatus, newStatus);
        stateMachine.validateTransition(oldStatus, newStatus);

        application.setStatus(newStatus);
        if (newStatus == ApplicationStatus.APPLIED && application.getAppliedDate() == null) {
            application.setAppliedDate(LocalDate.now());
        }

        Application savedApplication = applicationRepository.save(application);

        ApplicationTimeline timeline = ApplicationTimeline.builder()
                .application(savedApplication)
                .previousStatus(oldStatus)
                .newStatus(newStatus)
                .note(request.note())
                .eventDate(request.eventDate() != null ? request.eventDate() : OffsetDateTime.now())
                .build();

        timelineRepository.save(timeline);

        dashboardService.evictDashboardCache(currentUser.getId());

        log.info("Application {} status updated successfully to {}", id, newStatus);
        return ApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional
    public ApplicationResponse updateApplication(UUID id, UpdateApplicationRequest request, UserPrincipal currentUser) {
        Application application = applicationRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        if (request.appliedDate() != null) {
            application.setAppliedDate(request.appliedDate());
        }
        if (request.salaryOffered() != null) {
            application.setSalaryOffered(request.salaryOffered());
        }
        if (request.notes() != null) {
            application.setNotes(request.notes());
        }

        Application savedApplication = applicationRepository.save(application);
        dashboardService.evictDashboardCache(currentUser.getId());
        log.info("Updated application metadata for id: {}", id);
        return ApplicationResponse.fromEntity(savedApplication);
    }

    @Override
    @Transactional
    public void deleteApplication(UUID id, UserPrincipal currentUser) {
        Application application = applicationRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found with id: " + id));

        log.info("Deleting application {} and all related timeline/interview data for user {}", id, currentUser.getId());
        applicationRepository.delete(application);
        dashboardService.evictDashboardCache(currentUser.getId());
    }
}
