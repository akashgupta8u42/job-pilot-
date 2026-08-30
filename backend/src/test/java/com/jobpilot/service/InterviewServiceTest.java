package com.jobpilot.service;

import com.jobpilot.dto.interview.CreateInterviewRequest;
import com.jobpilot.dto.interview.InterviewResponse;
import com.jobpilot.dto.interview.UpdateInterviewRequest;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Application;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private DashboardService dashboardService;

    @InjectMocks
    private InterviewServiceImpl interviewService;

    private User testUser;
    private UserPrincipal userPrincipal;
    private Application testApplication;
    private Interview testInterview;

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

        Job job = Job.builder()
                .user(testUser)
                .title("Software Engineer")
                .company("Google")
                .rawDescription("Java")
                .build();
        job.setId(UUID.randomUUID());

        testApplication = Application.builder()
                .user(testUser)
                .job(job)
                .status(ApplicationStatus.INTERVIEWING)
                .build();
        testApplication.setId(UUID.randomUUID());

        testInterview = Interview.builder()
                .application(testApplication)
                .roundName("Round 1: System Design")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .scheduledAt(OffsetDateTime.now().plusDays(2))
                .durationMinutes(45)
                .interviewerNames("Sarah Jenkins")
                .meetingLink("https://meet.google.com/abc-def-ghi")
                .notes("Focus on distributed caching and sharding")
                .build();
        testInterview.setId(UUID.randomUUID());
    }

    @Test
    @DisplayName("Should schedule an interview round successfully")
    void shouldCreateInterviewSuccessfully() {
        CreateInterviewRequest request = new CreateInterviewRequest(
                "Round 1: System Design",
                InterviewType.SYSTEM_DESIGN,
                OffsetDateTime.now().plusDays(2),
                45,
                "Sarah Jenkins",
                "https://meet.google.com/abc-def-ghi",
                "Focus on distributed caching and sharding"
        );

        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));
        when(interviewRepository.save(any(Interview.class))).thenAnswer(i -> {
            Interview interview = i.getArgument(0);
            interview.setId(UUID.randomUUID());
            return interview;
        });

        InterviewResponse response = interviewService.createInterview(testApplication.getId(), request, userPrincipal);

        assertThat(response).isNotNull();
        assertThat(response.roundName()).isEqualTo("Round 1: System Design");
        assertThat(response.interviewType()).isEqualTo(InterviewType.SYSTEM_DESIGN);
        assertThat(response.durationMinutes()).isEqualTo(45);
        assertThat(response.interviewerNames()).isEqualTo("Sarah Jenkins");
    }

    @Test
    @DisplayName("Should fail interview creation if application not found for user")
    void shouldFailCreateInterviewWhenApplicationNotFound() {
        CreateInterviewRequest request = new CreateInterviewRequest(
                "Screening",
                InterviewType.HR_SCREEN,
                OffsetDateTime.now().plusDays(1),
                30,
                null,
                null,
                null
        );

        when(applicationRepository.findByIdAndUserId(any(UUID.class), any(UUID.class)))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> interviewService.createInterview(UUID.randomUUID(), request, userPrincipal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Application not found");
    }

    @Test
    @DisplayName("Should list interview rounds for application")
    void shouldGetInterviewsByApplication() {
        when(applicationRepository.findByIdAndUserId(testApplication.getId(), testUser.getId()))
                .thenReturn(Optional.of(testApplication));
        when(interviewRepository.findByApplicationIdOrderByScheduledAtAsc(testApplication.getId()))
                .thenReturn(List.of(testInterview));

        List<InterviewResponse> list = interviewService.getInterviewsByApplication(testApplication.getId(), userPrincipal);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).roundName()).isEqualTo("Round 1: System Design");
    }

    @Test
    @DisplayName("Should update interview details")
    void shouldUpdateInterviewSuccessfully() {
        UpdateInterviewRequest request = new UpdateInterviewRequest(
                "Round 1: Architecture Review",
                InterviewType.TECHNICAL,
                OffsetDateTime.now().plusDays(3),
                60,
                "Sarah Jenkins & Bob Smith",
                "https://zoom.us/j/123456",
                "Rescheduled to include Bob"
        );

        when(interviewRepository.findById(testInterview.getId())).thenReturn(Optional.of(testInterview));
        when(interviewRepository.save(any(Interview.class))).thenAnswer(i -> i.getArgument(0));

        InterviewResponse response = interviewService.updateInterview(testInterview.getId(), request, userPrincipal);

        assertThat(response.roundName()).isEqualTo("Round 1: Architecture Review");
        assertThat(response.interviewType()).isEqualTo(InterviewType.TECHNICAL);
        assertThat(response.durationMinutes()).isEqualTo(60);
        assertThat(response.interviewerNames()).isEqualTo("Sarah Jenkins & Bob Smith");
    }

    @Test
    @DisplayName("Should fail update if interview belongs to different user")
    void shouldFailUpdateWhenCrossUser() {
        User otherUser = User.builder()
                .email("other@example.com")
                .passwordHash("hashed")
                .firstName("Other")
                .lastName("User")
                .role(Role.ROLE_USER)
                .build();
        otherUser.setId(UUID.randomUUID());
        testApplication.setUser(otherUser);

        UpdateInterviewRequest request = new UpdateInterviewRequest(
                "Round 1",
                InterviewType.TECHNICAL,
                OffsetDateTime.now().plusDays(1),
                60,
                null,
                null,
                null
        );

        when(interviewRepository.findById(testInterview.getId())).thenReturn(Optional.of(testInterview));

        assertThatThrownBy(() -> interviewService.updateInterview(testInterview.getId(), request, userPrincipal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Interview not found");
    }

    @Test
    @DisplayName("Should delete interview round")
    void shouldDeleteInterviewSuccessfully() {
        when(interviewRepository.findById(testInterview.getId())).thenReturn(Optional.of(testInterview));

        interviewService.deleteInterview(testInterview.getId(), userPrincipal);

        verify(interviewRepository).delete(testInterview);
    }
}
