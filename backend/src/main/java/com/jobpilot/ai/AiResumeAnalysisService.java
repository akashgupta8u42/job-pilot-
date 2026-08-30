package com.jobpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import com.jobpilot.util.HashUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AiResumeAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiResumeAnalysisService.class);
    public static final String CACHE_KEY_PREFIX = "resume:ai:";
    public static final Duration CACHE_TTL = Duration.ofHours(24);

    private final AiClient aiClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ResumeAnalysisResult analyzeResumeCached(String rawResumeText) {
        String textHash = HashUtils.sha256Hex(rawResumeText);
        String cacheKey = CACHE_KEY_PREFIX + textHash;

        try {
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null && !cachedJson.isBlank()) {
                log.info("Redis cache hit for resume AI analysis with key: {}", cacheKey);
                return objectMapper.readValue(cachedJson, ResumeAnalysisResult.class);
            }
        } catch (Exception e) {
            log.warn("Failed to read from Redis cache for key {}: {}. Proceeding to direct AI analysis.", cacheKey, e.getMessage());
        }

        log.info("Redis cache miss for key: {}. Executing AI resume analysis.", cacheKey);
        ResumeAnalysisResult result = aiClient.analyzeResume(rawResumeText);

        try {
            String jsonResult = objectMapper.writeValueAsString(result);
            redisTemplate.opsForValue().set(cacheKey, jsonResult, CACHE_TTL);
            log.debug("Stored resume AI analysis in Redis cache with key: {} and TTL 24h", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to write AI analysis to Redis cache for key {}: {}", cacheKey, e.getMessage());
        }

        return result;
    }

    public void evictCache(String rawResumeText) {
        if (rawResumeText == null || rawResumeText.isBlank()) {
            return;
        }
        String textHash = HashUtils.sha256Hex(rawResumeText);
        String cacheKey = CACHE_KEY_PREFIX + textHash;
        try {
            redisTemplate.delete(cacheKey);
            log.info("Evicted resume AI analysis cache key: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to evict Redis cache key {}: {}", cacheKey, e.getMessage());
        }
    }
}
