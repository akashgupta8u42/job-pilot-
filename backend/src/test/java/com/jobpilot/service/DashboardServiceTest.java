package com.jobpilot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.analytics.DashboardSummaryResponse;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationTimelineRepository timelineRepository;

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private ResumeJobMatchRepository matchRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper().registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());

    @InjectMocks
    private DashboardServiceImpl dashboardService;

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
    @DisplayName("Dashboard: Should compute summary on cache miss and store in Redis with 5m TTL")
    void shouldComputeDashboardSummaryOnCacheMiss() {
        String cacheKey = "user:" + testUser.getId() + ":dashboard";

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cacheKey)).thenReturn(null);

        when(applicationRepository.countByUserId(testUser.getId())).thenReturn(5L);
        when(applicationRepository.countActiveApplicationsByUserId(testUser.getId())).thenReturn(3L);
        when(interviewRepository.countUpcomingInterviewsByUserId(eq(testUser.getId()), any(OffsetDateTime.class))).thenReturn(2L);
        when(applicationRepository.findByUserIdAndStatus(testUser.getId(), ApplicationStatus.OFFER)).thenReturn(List.of(new Application()));
        when(applicationRepository.findByUserIdAndStatus(testUser.getId(), ApplicationStatus.ACCEPTED)).thenReturn(Collections.emptyList());
        when(matchRepository.getAverageMatchScoreByUserId(testUser.getId())).thenReturn(85.4);

        Job job = Job.builder().title("Staff Engineer").company("MegaCorp").build();
        Application app = Application.builder().job(job).build();
        Interview interview = Interview.builder()
                .application(app)
                .roundName("System Design")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .scheduledAt(OffsetDateTime.now().plusDays(2))
                .build();
        interview.setId(UUID.randomUUID());

        when(interviewRepository.findUpcomingInterviewsByUserId(eq(testUser.getId()), any(OffsetDateTime.class), any(Pageable.class)))
                .thenReturn(List.of(interview));

        ApplicationTimeline timeline = ApplicationTimeline.builder()
                .application(app)
                .previousStatus(ApplicationStatus.SCREENING)
                .newStatus(ApplicationStatus.INTERVIEWING)
                .note("Cleared HR")
                .eventDate(OffsetDateTime.now())
                .build();
        timeline.setId(UUID.randomUUID());

        when(timelineRepository.findRecentTimelineByUserId(eq(testUser.getId()), any(Pageable.class)))
                .thenReturn(List.of(timeline));

        DashboardSummaryResponse response = dashboardService.getDashboardSummary(userPrincipal);

        assertThat(response).isNotNull();
        assertThat(response.totalApplications()).isEqualTo(5L);
        assertThat(response.activeApplications()).isEqualTo(3L);
        assertThat(response.activeInterviews()).isEqualTo(2L);
        assertThat(response.offersReceived()).isEqualTo(1L);
        assertThat(response.averageMatchScore()).isEqualTo(85);
        assertThat(response.upcomingInterviews()).hasSize(1);
        assertThat(response.recentActivity()).hasSize(1);

        verify(valueOperations).set(eq(cacheKey), any(String.class), eq(Duration.ofMinutes(5)));
    }

    @Test
    @DisplayName("Dashboard: Should return cached response directly on cache hit")
    void shouldReturnCachedDashboardSummaryOnCacheHit() throws Exception {
        String cacheKey = "user:" + testUser.getId() + ":dashboard";
        DashboardSummaryResponse cachedResponse = new DashboardSummaryResponse(
                10L, 4L, 1L, 2L, 88, Collections.emptyList(), Collections.emptyList()
        );
        String cachedJson = objectMapper.writeValueAsString(cachedResponse);

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(cacheKey)).thenReturn(cachedJson);

        DashboardSummaryResponse response = dashboardService.getDashboardSummary(userPrincipal);

        assertThat(response).isNotNull();
        assertThat(response.totalApplications()).isEqualTo(10L);
        assertThat(response.activeApplications()).isEqualTo(4L);
        assertThat(response.averageMatchScore()).isEqualTo(88);

        // Repositories should not be queried on cache hit
        verify(applicationRepository, never()).countByUserId(any());
        verify(matchRepository, never()).getAverageMatchScoreByUserId(any());
    }

    @Test
    @DisplayName("Dashboard: Should evict user dashboard cache")
    void shouldEvictDashboardCache() {
        dashboardService.evictDashboardCache(testUser.getId());

        String cacheKey = "user:" + testUser.getId() + ":dashboard";
        verify(redisTemplate).delete(cacheKey);
    }
}
