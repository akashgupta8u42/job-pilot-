package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.application.UpdateStatusRequest;
import com.jobpilot.model.Application;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class DashboardControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationTimelineRepository timelineRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @Autowired
    private ResumeJobMatchRepository matchRepository;

    @Autowired
    private StringRedisTemplate redisTemplate;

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
        matchRepository.deleteAll();
        jobRepository.deleteAll();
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

        // Clear any previous dashboard cache keys
        redisTemplate.delete("user:" + user1.getId() + ":dashboard");
        redisTemplate.delete("user:" + user2.getId() + ":dashboard");
    }

    @Test
    @DisplayName("GET /api/v1/dashboard/summary - Should compute summary, write to Redis cache, and return 200")
    void shouldComputeAndCacheDashboardSummary() throws Exception {
        Job job = jobRepository.save(Job.builder()
                .user(user1)
                .title("Senior Cloud Architect")
                .company("CloudScale")
                .rawDescription("AWS, Distributed Systems")
                .build());

        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job)
                .status(ApplicationStatus.INTERVIEWING)
                .build());

        interviewRepository.save(Interview.builder()
                .application(app)
                .roundName("System Design")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .scheduledAt(OffsetDateTime.now().plusDays(3))
                .durationMinutes(60)
                .build());

        String cacheKey = "user:" + user1.getId() + ":dashboard";
        assertThat(redisTemplate.hasKey(cacheKey)).isFalse();

        // First call - Cache miss & populate
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(1))
                .andExpect(jsonPath("$.activeApplications").value(1))
                .andExpect(jsonPath("$.activeInterviews").value(1))
                .andExpect(jsonPath("$.upcomingInterviews").isArray())
                .andExpect(jsonPath("$.upcomingInterviews.length()").value(1))
                .andExpect(jsonPath("$.upcomingInterviews[0].roundName").value("System Design"));

        // Verify Redis cache key exists and has TTL <= 300s
        assertThat(redisTemplate.hasKey(cacheKey)).isTrue();
        Long ttl = redisTemplate.getExpire(cacheKey);
        assertThat(ttl).isNotNull();
        assertThat(ttl).isGreaterThan(0).isLessThanOrEqualTo(300);

        // Second call - Cache hit
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(1));

        // Mutate application status -> Should evict cache
        UpdateStatusRequest statusRequest = new UpdateStatusRequest(
                ApplicationStatus.OFFER,
                "Received offer",
                OffsetDateTime.now()
        );

        mockMvc.perform(patch("/api/v1/applications/" + app.getId() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isOk());

        // Cache must be evicted
        assertThat(redisTemplate.hasKey(cacheKey)).isFalse();

        // Subsequent dashboard call gets fresh metrics reflecting OFFER
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offersReceived").value(1));

        assertThat(redisTemplate.hasKey(cacheKey)).isTrue();
    }

    @Test
    @DisplayName("Cross-user isolation: User 2 has separate empty dashboard and separate cache key")
    void shouldEnforceCrossUserIsolationInDashboard() throws Exception {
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
                .build());

        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalApplications").value(0))
                .andExpect(jsonPath("$.activeApplications").value(0))
                .andExpect(jsonPath("$.upcomingInterviews").isEmpty())
                .andExpect(jsonPath("$.recentActivity").isEmpty());

        assertThat(redisTemplate.hasKey("user:" + user2.getId() + ":dashboard")).isTrue();
        assertThat(redisTemplate.hasKey("user:" + user1.getId() + ":dashboard")).isFalse();
    }

    @Test
    @DisplayName("Unauthenticated request to dashboard returns 401 Unauthorized")
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary"))
                .andExpect(status().isUnauthorized());
    }
}
