package com.jobpilot.service;

import com.jobpilot.dto.application.ApplicationDetailResponse;
import com.jobpilot.dto.application.ApplicationResponse;
import com.jobpilot.dto.application.CreateApplicationRequest;
import com.jobpilot.dto.application.UpdateApplicationRequest;
import com.jobpilot.dto.application.UpdateStatusRequest;
import com.jobpilot.exception.InvalidStateTransitionException;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.workflow.ApplicationStateMachine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationTimelineRepository timelineRepository;

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DashboardService dashboardService;

    @Spy
    private ApplicationStateMachine stateMachine = new ApplicationStateMachine();

    @InjectMocks
    private ApplicationServiceImpl applicationService;

    private User testUser;
    private UserPrincipal userPrincipal;
    private Job testJob;
    private Resume testResume;
    private Application testApplication;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .email("alex@example.com")
                .passwordHash("hashed")
                .firstName("Alex")
                .lastName("Doe")
                .role(Role.ROLE_USER)
                .build();
        testUser.setId(UUID.randomUUID());

        userPrincipal = new UserPrincipal(testUser.getId(), testUser.getEmail(), "hashed", Role.ROLE_USER, java.util.Collections.emptyList());

        testJob = Job.builder()
                .user(testUser)
                .title("Backend Engineer")
                .company("Acme Corp")
                .rawDescription("Java, Spring Boot")
                .build();
        testJob.setId(UUID.randomUUID());

        testResume = Resume.builder()
                .user(testUser)
                .fileName("resume.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("path/to/resume.pdf")
                .rawText("Java developer with 5 years experience")
                .build();
        testResume.setId(UUID.randomUUID());

        testApplication = Application.builder()
                .user(testUser)
                .job(testJob)
                .resume(testResume)
                .status(ApplicationStatus.WISHLIST)
                .appliedDate(LocalDate.now())
                .salaryOffered("$120,000")
                .notes("Referral application")
                .build();
        testApplication.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Should create application with default status and record initial timeline event")
    void shouldCreateApplicationSuccessfully() {
        CreateApplicationRequest request = new CreateApplicationRequest(
                testJob.getId(),
                testResume.getId(),
                ApplicationStatus.WISHLIST,
                null,
                "$120,000",
                "Referral from John"
        );

        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(jobRepository.findByIdAndUserId(testJob.getId(), testUser.getId())).thenReturn(Optional.of(testJob));
        when(resumeRepository.findByIdAndUserId(testResume.getId(), testUser.getId())).thenReturn(Optional.of(testResume));
        when(applicationRepository.save(any(Application.class))).thenAnswer(invocation -> {
            Application app = invocation.getArgument(0);
            app.setId(UUID.randomUUID());
            return app;
        });

        ApplicationResponse response = applicationService.createApplication(request, userPrincipal);

        assertThat(response).isNotNull();
        assertThat(response.jobId()).isEqualTo(testJob.getId());
        assertThat(response.jobTitle()).isEqualTo("Backend Engineer");
        assertThat(response.company()).isEqualTo("Acme Corp");
        assertThat(response.status()).isEqualTo(ApplicationStatus.WISHLIST);

        ArgumentCaptor<ApplicationTimeline> timelineCaptor = ArgumentCaptor.forClass(ApplicationTimeline.class);
        verify(timelineRepository).save(timelineCaptor.capture());
        ApplicationTimeline savedTimeline = timelineCaptor.getValue();
        assertThat(savedTimeline.getPreviousStatus()).isNull();
        assertThat(savedTimeline.getNewStatus()).isEqualTo(ApplicationStatus.WISHLIST);
        assertThat(savedTimeline.getNote()).isEqualTo("Referral from John");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException if job is not owned by user")
    void shouldFailCreateWhenJobNotFound() {
        CreateApplicationRequest request = new CreateApplicationRequest(
                UUID.randomUUID(),
                null,
                ApplicationStatus.WISHLIST,
                null,
                null,
                null
        );

        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(jobRepository.findByIdAndUserId(any(UUID.class), eq(testUser.getId()))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.createApplication(request, userPrincipal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Job not found");

        verify(applicationRepository, never()).save(any());
        verify(timelineRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException if resume is not owned by user")
    void shouldFailCreateWhenResumeNotFound() {
        CreateApplicationRequest request = new CreateApplicationRequest(
                testJob.getId(),
                UUID.randomUUID(),
                ApplicationStatus.WISHLIST,
                null,
                null,
                null
        );

        when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));
        when(jobRepository.findByIdAndUserId(testJob.getId(), testUser.getId())).thenReturn(Optional.of(testJob));
        when(resumeRepository.findByIdAndUserId(any(UUID.class), eq(testUser.getId()))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.createApplication(request, userPrincipal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Resume not found");

        verify(applicationRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get paginated applications with status filter")
    void shouldGetApplicationsWithStatusFilter() {
        Pageable pageable = PageRequest.of(0, 10);
        when(applicationRepository.findByUserIdAndStatus(testUser.getId(), ApplicationStatus.WISHLIST, pageable))
                .thenReturn(new PageImpl<>(List.of(testApplication), pageable, 1));

        Page<ApplicationResponse> result = applicationService.getApplications(userPrincipal, ApplicationStatus.WISHLIST, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).id()).isEqualTo(testApplication.getId());
    }

    @Test
    @DisplayName("Should get application detail with timeline and interviews")
    void shouldGetApplicationDetailById() {
        ApplicationTimeline timeline = ApplicationTimeline.builder()
                .id(UUID.randomUUID())
                .application(testApplication)
                .previousStatus(null)
                .newStatus(ApplicationStatus.WISHLIST)
                .note("Created")
                .eventDate(OffsetDateTime.now())
                .build();

        Interview interview = Interview.builder()
                .application(testApplication)
                .roundName("Technical Screening")
                .interviewType(InterviewType.TECHNICAL)
                .scheduledAt(OffsetDateTime.now().plusDays(3))
                .durationMinutes(60)
                .build();
        interview.setId(UUID.randomUUID());

        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));
        when(timelineRepository.findByApplicationIdOrderByCreatedAtDesc(testApplication.getId()))
                .thenReturn(List.of(timeline));
        when(interviewRepository.findByApplicationIdOrderByScheduledAtAsc(testApplication.getId()))
                .thenReturn(List.of(interview));

        ApplicationDetailResponse detail = applicationService.getApplicationById(testApplication.getId(), userPrincipal);

        assertThat(detail).isNotNull();
        assertThat(detail.id()).isEqualTo(testApplication.getId());
        assertThat(detail.job()).isNotNull();
        assertThat(detail.job().title()).isEqualTo("Backend Engineer");
        assertThat(detail.timeline()).hasSize(1);
        assertThat(detail.interviews()).hasSize(1);
    }

    @Test
    @DisplayName("Should transition status and create timeline record")
    void shouldUpdateStatusSuccessfully() {
        UpdateStatusRequest request = new UpdateStatusRequest(
                ApplicationStatus.APPLIED,
                "Submitted application via careers portal",
                OffsetDateTime.now()
        );

        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));
        when(applicationRepository.save(any(Application.class))).thenAnswer(i -> i.getArgument(0));

        ApplicationResponse response = applicationService.updateStatus(testApplication.getId(), request, userPrincipal);

        assertThat(response.status()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(testApplication.getStatus()).isEqualTo(ApplicationStatus.APPLIED);

        ArgumentCaptor<ApplicationTimeline> captor = ArgumentCaptor.forClass(ApplicationTimeline.class);
        verify(timelineRepository).save(captor.capture());
        ApplicationTimeline timeline = captor.getValue();
        assertThat(timeline.getPreviousStatus()).isEqualTo(ApplicationStatus.WISHLIST);
        assertThat(timeline.getNewStatus()).isEqualTo(ApplicationStatus.APPLIED);
        assertThat(timeline.getNote()).isEqualTo("Submitted application via careers portal");
    }

    @Test
    @DisplayName("Should reject invalid state transition")
    void shouldRejectInvalidStateTransition() {
        testApplication.setStatus(ApplicationStatus.OFFER);

        UpdateStatusRequest request = new UpdateStatusRequest(
                ApplicationStatus.WISHLIST,
                "Going back to wishlist",
                OffsetDateTime.now()
        );

        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));

        assertThatThrownBy(() -> applicationService.updateStatus(testApplication.getId(), request, userPrincipal))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("Invalid status transition from OFFER to WISHLIST");

        verify(timelineRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update application metadata")
    void shouldUpdateApplicationMetadata() {
        UpdateApplicationRequest request = new UpdateApplicationRequest(
                LocalDate.of(2026, 8, 15),
                "$140,000",
                "Updated recruiter notes"
        );

        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));
        when(applicationRepository.save(any(Application.class))).thenAnswer(i -> i.getArgument(0));

        ApplicationResponse response = applicationService.updateApplication(testApplication.getId(), request, userPrincipal);

        assertThat(response.appliedDate()).isEqualTo(LocalDate.of(2026, 8, 15));
        assertThat(response.salaryOffered()).isEqualTo("$140,000");
        assertThat(response.notes()).isEqualTo("Updated recruiter notes");
    }

    @Test
    @DisplayName("Should delete application")
    void shouldDeleteApplication() {
        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));

        applicationService.deleteApplication(testApplication.getId(), userPrincipal);

        verify(applicationRepository).delete(testApplication);
    }
}
