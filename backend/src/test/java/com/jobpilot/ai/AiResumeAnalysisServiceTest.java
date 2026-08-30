package com.jobpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import com.jobpilot.dto.ai.SkillsDto;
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
class AiResumeAnalysisServiceTest {

    @Mock
    private AiClient aiClient;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private AiResumeAnalysisService aiResumeAnalysisService;

    private String rawResumeText;
    private String expectedCacheKey;

    @BeforeEach
    void setUp() {
        rawResumeText = "Alex Rivera - Senior Java Developer with Spring Boot & Docker.";
        expectedCacheKey = AiResumeAnalysisService.CACHE_KEY_PREFIX + HashUtils.sha256Hex(rawResumeText);
    }

    @Test
    @DisplayName("Should return cached AI analysis on Redis cache hit without calling AiClient")
    void shouldReturnCachedAnalysisOnHit() throws Exception {
        String cachedJson = "{\"summary\":\"Cached summary\"}";
        ResumeAnalysisResult cachedResult = new ResumeAnalysisResult(
                "Cached summary",
                new SkillsDto(List.of("Java"), List.of("Spring Boot"), List.of(), List.of("Docker")),
                List.of(),
                List.of(),
                List.of()
        );

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(expectedCacheKey)).thenReturn(cachedJson);
        when(objectMapper.readValue(cachedJson, ResumeAnalysisResult.class)).thenReturn(cachedResult);

        ResumeAnalysisResult result = aiResumeAnalysisService.analyzeResumeCached(rawResumeText);

        assertThat(result).isNotNull();
        assertThat(result.summary()).isEqualTo("Cached summary");
        verify(aiClient, never()).analyzeResume(any());
    }

    @Test
    @DisplayName("Should execute AiClient on Redis cache miss and populate cache with 24-hour TTL")
    void shouldExecuteAiClientOnMissAndCache() throws Exception {
        ResumeAnalysisResult freshResult = new ResumeAnalysisResult(
                "Fresh AI summary",
                new SkillsDto(List.of("Java"), List.of(), List.of(), List.of()),
                List.of("Built APIs"),
                List.of("Strong backend"),
                List.of("Add metrics")
        );
        String serializedJson = "{\"summary\":\"Fresh AI summary\"}";

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(expectedCacheKey)).thenReturn(null);
        when(aiClient.analyzeResume(rawResumeText)).thenReturn(freshResult);
        when(objectMapper.writeValueAsString(freshResult)).thenReturn(serializedJson);

        ResumeAnalysisResult result = aiResumeAnalysisService.analyzeResumeCached(rawResumeText);

        assertThat(result).isNotNull();
        assertThat(result.summary()).isEqualTo("Fresh AI summary");
        verify(aiClient).analyzeResume(rawResumeText);
        verify(valueOperations).set(eq(expectedCacheKey), eq(serializedJson), eq(Duration.ofHours(24)));
    }

    @Test
    @DisplayName("Should evict Redis cache key for resume text")
    void shouldEvictCache() {
        aiResumeAnalysisService.evictCache(rawResumeText);
        verify(redisTemplate).delete(expectedCacheKey);
    }
}
