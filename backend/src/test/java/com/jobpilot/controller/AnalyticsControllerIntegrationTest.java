package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class AnalyticsControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationTimelineRepository timelineRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User user1;
    private String token1;

    private User user2;
    private String token2;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        timelineRepository.deleteAll();
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        resumeRepository.deleteAll();
        userRepository.deleteAll();

        user1 = userRepository.save(User.builder()
                .email("user1@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("One")
                .role(Role.ROLE_USER)
                .build());
        token1 = jwtTokenProvider.generateAccessToken(user1.getId(), user1.getEmail(), user1.getRole().name());

        user2 = userRepository.save(User.builder()
                .email("user2@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("Two")
                .role(Role.ROLE_USER)
                .build());
        token2 = jwtTokenProvider.generateAccessToken(user2.getId(), user2.getEmail(), user2.getRole().name());
    }

    @Test
    @DisplayName("GET /api/v1/analytics/funnel - Should return conversion rates for authenticated user")
    void shouldReturnFunnelStats() throws Exception {
        Job job = jobRepository.save(Job.builder()
                .user(user1)
                .title("Software Engineer")
                .company("Acme")
                .rawDescription("Java")
                .build());

        Application app1 = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job)
                .status(ApplicationStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .build());

        Application app2 = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job)
                .status(ApplicationStatus.INTERVIEWING)
                .appliedDate(LocalDate.now())
                .build());

        mockMvc.perform(get("/api/v1/analytics/funnel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(2))
                .andExpect(jsonPath("$.appliedCount").value(2))
                .andExpect(jsonPath("$.screeningCount").value(1))
                .andExpect(jsonPath("$.interviewingCount").value(1))
                .andExpect(jsonPath("$.screeningRate").value(50.0))
                .andExpect(jsonPath("$.interviewRate").value(100.0));
    }

    @Test
    @DisplayName("GET /api/v1/analytics/skills - Should return top demanded skills vs primary resume")
    void shouldReturnSkillAnalytics() throws Exception {
        jobRepository.save(Job.builder()
                .user(user1)
                .title("Backend Engineer")
                .company("Acme")
                .rawDescription("Java, Spring Boot, Docker")
                .parsedSkills("[\"Java\",\"Spring Boot\",\"Docker\"]")
                .build());

        jobRepository.save(Job.builder()
                .user(user1)
                .title("Cloud Engineer")
                .company("Beta")
                .rawDescription("Java, AWS, Docker")
                .parsedSkills("[\"Java\",\"AWS\",\"Docker\"]")
                .build());

        resumeRepository.save(Resume.builder()
                .user(user1)
                .isPrimary(true)
                .fileName("alex.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("/tmp/alex.pdf")
                .rawText("Java developer with Spring Boot expertise")
                .parsedData("{\"skills\":{\"languages\":[\"Java\"],\"frameworks\":[\"Spring Boot\"]}}")
                .build());

        mockMvc.perform(get("/api/v1/analytics/skills")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalJobsAnalyzed").value(2))
                .andExpect(jsonPath("$.topDemandedSkills").isArray())
                .andExpect(jsonPath("$.topDemandedSkills[0].skillName").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/v1/analytics/velocity - Should return weekly and monthly points")
    void shouldReturnVelocityStats() throws Exception {
        Job job = jobRepository.save(Job.builder()
                .user(user1)
                .title("Software Engineer")
                .company("Acme")
                .rawDescription("Java")
                .build());

        applicationRepository.save(Application.builder()
                .user(user1)
                .job(job)
                .status(ApplicationStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .build());

        mockMvc.perform(get("/api/v1/analytics/velocity?timeframe=weekly")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeframe").value("weekly"))
                .andExpect(jsonPath("$.velocityPoints").isArray())
                .andExpect(jsonPath("$.velocityPoints.length()").value(8))
                .andExpect(jsonPath("$.totalSubmitted").value(1));

        mockMvc.perform(get("/api/v1/analytics/velocity?timeframe=monthly")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timeframe").value("monthly"))
                .andExpect(jsonPath("$.velocityPoints.length()").value(6));
    }

    @Test
    @DisplayName("Cross-user isolation: User 2 sees zero analytics metrics")
    void shouldEnforceCrossUserIsolationInAnalytics() throws Exception {
        Job job = jobRepository.save(Job.builder()
                .user(user1)
                .title("Software Engineer")
                .company("Acme")
                .rawDescription("Java")
                .build());

        applicationRepository.save(Application.builder()
                .user(user1)
                .job(job)
                .status(ApplicationStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .build());

        mockMvc.perform(get("/api/v1/analytics/funnel")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0))
                .andExpect(jsonPath("$.appliedCount").value(0));
    }

    @Test
    @DisplayName("Unauthenticated request to analytics returns 401 Unauthorized")
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/funnel"))
                .andExpect(status().isUnauthorized());
    }
}
