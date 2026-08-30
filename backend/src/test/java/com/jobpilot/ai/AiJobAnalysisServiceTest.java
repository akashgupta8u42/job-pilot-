package com.jobpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.util.HashUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiJobAnalysisServiceTest {

    @Mock
    private AiClient aiClient;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private AiJobAnalysisService aiJobAnalysisService;

    private String rawJobDescription;
    private String expectedCacheKey;

    @BeforeEach
    void setUp() {
        rawJobDescription = "We are seeking a Senior Java Engineer with Spring Boot and AWS experience.";
        expectedCacheKey = AiJobAnalysisService.CACHE_KEY_PREFIX + HashUtils.sha256Hex(rawJobDescription);
    }

    @Test
    @DisplayName("Should return cached job requirements on Redis cache hit without calling AiClient")
    void shouldReturnCachedJobRequirementsOnHit() throws Exception {
        String cachedJson = "{\"title\":\"Senior Java Engineer\"}";
        JobRequirementsResult cachedResult = new JobRequirementsResult(
                "Senior Java Engineer",
                List.of("Java", "Spring Boot"),
                List.of("AWS"),
                "Senior",
                List.of("Design APIs"),
                List.of("CS Degree")
        );

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(expectedCacheKey)).thenReturn(cachedJson);
        when(objectMapper.readValue(cachedJson, JobRequirementsResult.class)).thenReturn(cachedResult);

        JobRequirementsResult result = aiJobAnalysisService.extractJobRequirementsCached(rawJobDescription);

        assertThat(result).isNotNull();
        assertThat(result.title()).isEqualTo("Senior Java Engineer");
        verify(aiClient, never()).extractJobRequirements(any());
    }

    @Test
    @DisplayName("Should execute AiClient on Redis cache miss and populate cache with 24-hour TTL")
    void shouldExecuteAiClientOnMissAndCache() throws Exception {
        JobRequirementsResult freshResult = new JobRequirementsResult(
                "Senior Java Engineer",
                List.of("Java", "Spring Boot"),
                List.of("AWS"),
                "Senior",
                List.of("Build microservices"),
                List.of("5+ years experience")
        );
        String serializedJson = "{\"title\":\"Senior Java Engineer\"}";

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(expectedCacheKey)).thenReturn(null);
        when(aiClient.extractJobRequirements(rawJobDescription)).thenReturn(freshResult);
        when(objectMapper.writeValueAsString(freshResult)).thenReturn(serializedJson);

        JobRequirementsResult result = aiJobAnalysisService.extractJobRequirementsCached(rawJobDescription);

        assertThat(result).isNotNull();
        assertThat(result.title()).isEqualTo("Senior Java Engineer");
        verify(aiClient).extractJobRequirements(rawJobDescription);
        verify(valueOperations).set(eq(expectedCacheKey), eq(serializedJson), eq(Duration.ofHours(24)));
    }

    @Test
    @DisplayName("Should evict Redis cache key for job description")
    void shouldEvictCache() {
        aiJobAnalysisService.evictCache(rawJobDescription);
        verify(redisTemplate).delete(expectedCacheKey);
    }
}
