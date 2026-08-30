package com.jobpilot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.analytics.DashboardSummaryResponse;
import com.jobpilot.dto.analytics.RecentActivityDto;
import com.jobpilot.dto.analytics.UpcomingInterviewDto;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardServiceImpl.class);
    private static final Duration DASHBOARD_CACHE_TTL = Duration.ofMinutes(5);

    private final ApplicationRepository applicationRepository;
    private final ApplicationTimelineRepository timelineRepository;
    private final InterviewRepository interviewRepository;
    private final ResumeJobMatchRepository matchRepository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary(UserPrincipal currentUser) {
        UUID userId = currentUser.getId();
        String cacheKey = "user:" + userId + ":dashboard";

        // Check Redis Cache
        try {
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null && !cachedJson.isBlank()) {
                log.info("Redis cache hit for dashboard summary with key: {}", cacheKey);
                return objectMapper.readValue(cachedJson, DashboardSummaryResponse.class);
            }
        } catch (Exception e) {
            log.warn("Failed to retrieve or parse dashboard summary from Redis cache", e);
        }

        log.info("Computing dashboard summary for user: {}", userId);

        long totalApplications = applicationRepository.countByUserId(userId);
        long activeApplications = applicationRepository.countActiveApplicationsByUserId(userId);
        long activeInterviews = interviewRepository.countUpcomingInterviewsByUserId(userId, OffsetDateTime.now());

        long offerCount = applicationRepository.findByUserIdAndStatus(userId, ApplicationStatus.OFFER).size();
        long acceptedCount = applicationRepository.findByUserIdAndStatus(userId, ApplicationStatus.ACCEPTED).size();
        long offersReceived = offerCount + acceptedCount;

        Double avgScore = matchRepository.getAverageMatchScoreByUserId(userId);
        int averageMatchScore = avgScore != null ? (int) Math.round(avgScore) : 0;

        List<UpcomingInterviewDto> upcomingInterviews = interviewRepository
                .findUpcomingInterviewsByUserId(userId, OffsetDateTime.now(), PageRequest.of(0, 5))
                .stream()
                .map(UpcomingInterviewDto::fromEntity)
                .toList();

        List<RecentActivityDto> recentActivity = timelineRepository
                .findRecentTimelineByUserId(userId, PageRequest.of(0, 5))
                .stream()
                .map(RecentActivityDto::fromEntity)
                .toList();

        DashboardSummaryResponse response = new DashboardSummaryResponse(
                totalApplications,
                activeApplications,
                activeInterviews,
                offersReceived,
                averageMatchScore,
                upcomingInterviews,
                recentActivity
        );

        // Store in Redis Cache with 5-minute TTL
        try {
            String json = objectMapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(cacheKey, json, DASHBOARD_CACHE_TTL);
            log.info("Cached dashboard summary in Redis with key: {} (TTL 5m)", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to cache dashboard summary in Redis", e);
        }

        return response;
    }

    @Override
    public void evictDashboardCache(UUID userId) {
        if (userId == null) return;
        String cacheKey = "user:" + userId + ":dashboard";
        try {
            redisTemplate.delete(cacheKey);
            log.info("Evicted dashboard cache key: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to evict dashboard cache for key: {}", cacheKey, e);
        }
    }
}
