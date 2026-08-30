package com.jobpilot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.analytics.FunnelStatsResponse;
import com.jobpilot.dto.analytics.SkillAnalyticsResponse;
import com.jobpilot.dto.analytics.VelocityResponse;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationTimelineRepository timelineRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ResumeRepository resumeRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private AnalyticsServiceImpl analyticsService;

    private User testUser;
    private UserPrincipal userPrincipal;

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

        userPrincipal = new UserPrincipal(testUser.getId(), testUser.getEmail(), "hashed", Role.ROLE_USER, Collections.emptyList());
    }

    @Test
    @DisplayName("Funnel: Should compute exact conversion rates for known datasets")
    void shouldComputeExactFunnelRates() {
        // Dataset:
        // App 1: ACCEPTED (reached APPLIED, SCREENING, INTERVIEWING, OFFER, ACCEPTED)
        // App 2: OFFER (reached APPLIED, SCREENING, INTERVIEWING, OFFER)
        // App 3: INTERVIEWING (reached APPLIED, SCREENING, INTERVIEWING)
        // App 4: INTERVIEWING (reached APPLIED, SCREENING, INTERVIEWING)
        // App 5: SCREENING (reached APPLIED, SCREENING)
        // App 6: SCREENING (reached APPLIED, SCREENING)
        // App 7: APPLIED (reached APPLIED)
        // App 8: APPLIED (reached APPLIED)
        // App 9: REJECTED directly after applied (reached APPLIED)
        // App 10: WITHDRAWN directly after applied (reached APPLIED)
        // App 11: Pure WISHLIST (no applied date, not counted in applied)
        //
        // Total Applied = 10
        // Screening = 6 (Apps 1,2,3,4,5,6) -> screeningRate = 60.0%
        // Interviewing = 4 (Apps 1,2,3,4) -> interviewRate = (4 / 6) * 100 = 66.6667%
        // Offer = 2 (Apps 1,2) -> offerRate = (2 / 10) * 100 = 20.0%
        // Accepted = 1 (App 1) -> acceptanceRate = (1 / 2) * 100 = 50.0%

        Application app1 = createApp(ApplicationStatus.ACCEPTED, LocalDate.now());
        Application app2 = createApp(ApplicationStatus.OFFER, LocalDate.now());
        Application app3 = createApp(ApplicationStatus.INTERVIEWING, LocalDate.now());
        Application app4 = createApp(ApplicationStatus.INTERVIEWING, LocalDate.now());
        Application app5 = createApp(ApplicationStatus.SCREENING, LocalDate.now());
        Application app6 = createApp(ApplicationStatus.SCREENING, LocalDate.now());
        Application app7 = createApp(ApplicationStatus.APPLIED, LocalDate.now());
        Application app8 = createApp(ApplicationStatus.APPLIED, LocalDate.now());
        Application app9 = createApp(ApplicationStatus.REJECTED, LocalDate.now());
        Application app10 = createApp(ApplicationStatus.WITHDRAWN, LocalDate.now());
        Application app11 = createApp(ApplicationStatus.WISHLIST, null); // Pure wishlist

        List<Application> apps = List.of(app1, app2, app3, app4, app5, app6, app7, app8, app9, app10, app11);

        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(apps);
        when(timelineRepository.findAllByUserIdOrderByEventDateAsc(testUser.getId())).thenReturn(Collections.emptyList());

        FunnelStatsResponse response = analyticsService.getFunnelStats(userPrincipal);

        assertThat(response.totalApplications()).isEqualTo(11);
        assertThat(response.appliedCount()).isEqualTo(10);
        assertThat(response.screeningCount()).isEqualTo(6);
        assertThat(response.interviewingCount()).isEqualTo(4);
        assertThat(response.offerCount()).isEqualTo(2);
        assertThat(response.acceptedCount()).isEqualTo(1);
        assertThat(response.rejectedCount()).isEqualTo(1);
        assertThat(response.withdrawnCount()).isEqualTo(1);

        assertThat(response.screeningRate()).isCloseTo(60.0, within(0.01));
        assertThat(response.interviewRate()).isCloseTo(66.67, within(0.01));
        assertThat(response.offerRate()).isCloseTo(20.0, within(0.01));
        assertThat(response.acceptanceRate()).isCloseTo(50.0, within(0.01));
    }

    @Test
    @DisplayName("Funnel: Should count historical timeline transitions for rejected applications")
    void shouldCountHistoricalStageTransitions() {
        // App 1: currently REJECTED, but historically reached APPLIED -> SCREENING -> INTERVIEWING
        Application app1 = createApp(ApplicationStatus.REJECTED, LocalDate.now());

        ApplicationTimeline t1 = ApplicationTimeline.builder()
                .application(app1)
                .previousStatus(null)
                .newStatus(ApplicationStatus.APPLIED)
                .eventDate(OffsetDateTime.now().minusDays(10))
                .build();
        ApplicationTimeline t2 = ApplicationTimeline.builder()
                .application(app1)
                .previousStatus(ApplicationStatus.APPLIED)
                .newStatus(ApplicationStatus.SCREENING)
                .eventDate(OffsetDateTime.now().minusDays(7))
                .build();
        ApplicationTimeline t3 = ApplicationTimeline.builder()
                .application(app1)
                .previousStatus(ApplicationStatus.SCREENING)
                .newStatus(ApplicationStatus.INTERVIEWING)
                .eventDate(OffsetDateTime.now().minusDays(4))
                .build();
        ApplicationTimeline t4 = ApplicationTimeline.builder()
                .application(app1)
                .previousStatus(ApplicationStatus.INTERVIEWING)
                .newStatus(ApplicationStatus.REJECTED)
                .eventDate(OffsetDateTime.now().minusDays(1))
                .build();

        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(List.of(app1));
        when(timelineRepository.findAllByUserIdOrderByEventDateAsc(testUser.getId())).thenReturn(List.of(t1, t2, t3, t4));

        FunnelStatsResponse response = analyticsService.getFunnelStats(userPrincipal);

        assertThat(response.appliedCount()).isEqualTo(1);
        assertThat(response.screeningCount()).isEqualTo(1);
        assertThat(response.interviewingCount()).isEqualTo(1);
        assertThat(response.offerCount()).isEqualTo(0);
        assertThat(response.rejectedCount()).isEqualTo(1);
        assertThat(response.screeningRate()).isEqualTo(100.0);
        assertThat(response.interviewRate()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("Funnel: Should handle empty datasets and zero denominators without dividing by zero")
    void shouldHandleZeroDenominatorsSafely() {
        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(Collections.emptyList());
        when(timelineRepository.findAllByUserIdOrderByEventDateAsc(testUser.getId())).thenReturn(Collections.emptyList());

        FunnelStatsResponse response = analyticsService.getFunnelStats(userPrincipal);

        assertThat(response.totalApplications()).isEqualTo(0);
        assertThat(response.appliedCount()).isEqualTo(0);
        assertThat(response.screeningRate()).isEqualTo(0.0);
        assertThat(response.interviewRate()).isEqualTo(0.0);
        assertThat(response.offerRate()).isEqualTo(0.0);
        assertThat(response.acceptanceRate()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("Skills: Should compute demand frequencies and compare with primary resume")
    void shouldComputeSkillDemandAnalytics() {
        Job job1 = Job.builder()
                .user(testUser)
                .title("Backend Engineer")
                .parsedSkills("[\"Java\",\"Spring Boot\",\"PostgreSQL\",\"Docker\"]")
                .build();
        Job job2 = Job.builder()
                .user(testUser)
                .title("Full Stack Engineer")
                .parsedSkills("[\"Java\",\"React\",\"TypeScript\",\"Docker\"]")
                .build();
        Job job3 = Job.builder()
                .user(testUser)
                .title("Cloud Engineer")
                .parsedSkills("[\"Java\",\"AWS\",\"Docker\",\"Kubernetes\"]")
                .build();

        Resume resume = Resume.builder()
                .user(testUser)
                .isPrimary(true)
                .rawText("Expert in Java, Spring Boot, PostgreSQL, Docker")
                .parsedData("{\"skills\":{\"languages\":[\"Java\"],\"frameworks\":[\"Spring Boot\"],\"databases\":[\"PostgreSQL\"],\"tools\":[\"Docker\"]}}")
                .build();

        when(jobRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(List.of(job1, job2, job3));
        when(resumeRepository.findByUserIdAndIsPrimaryTrue(testUser.getId())).thenReturn(Optional.of(resume));

        SkillAnalyticsResponse response = analyticsService.getSkillAnalytics(userPrincipal);

        assertThat(response.totalJobsAnalyzed()).isEqualTo(3);
        assertThat(response.topDemandedSkills()).isNotEmpty();

        // Java and Docker appear in all 3 jobs (100%)
        assertThat(response.topDemandedSkills().get(0).demandPercentage()).isEqualTo(100.0);
        assertThat(response.topDemandedSkills().get(0).inPrimaryResume()).isTrue();

        // Check matched and missing counts
        assertThat(response.matchedSkillsCount()).isGreaterThan(0);
    }

    @Test
    @DisplayName("Velocity: Should group submissions by week and compute response time")
    void shouldComputeVelocityAndResponseTime() {
        OffsetDateTime now = OffsetDateTime.now();

        Application app1 = createApp(ApplicationStatus.SCREENING, LocalDate.now().minusDays(3));
        ApplicationTimeline tApplied = ApplicationTimeline.builder()
                .application(app1)
                .newStatus(ApplicationStatus.APPLIED)
                .eventDate(now.minusDays(5))
                .build();
        ApplicationTimeline tScreen = ApplicationTimeline.builder()
                .application(app1)
                .newStatus(ApplicationStatus.SCREENING)
                .eventDate(now.minusDays(3))
                .build();

        when(applicationRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(List.of(app1));
        when(timelineRepository.findAllByUserIdOrderByEventDateAsc(testUser.getId())).thenReturn(List.of(tApplied, tScreen));

        VelocityResponse response = analyticsService.getVelocityStats(userPrincipal, "weekly");

        assertThat(response.timeframe()).isEqualTo("weekly");
        assertThat(response.velocityPoints()).hasSize(8);
        assertThat(response.totalSubmitted()).isEqualTo(1);
        assertThat(response.averageResponseTimeDays()).isCloseTo(2.0, within(0.1));
    }

    private Application createApp(ApplicationStatus status, LocalDate appliedDate) {
        Application app = Application.builder()
                .user(testUser)
                .status(status)
                .appliedDate(appliedDate)
                .build();
        app.setId(UUID.randomUUID());
        return app;
    }
}
