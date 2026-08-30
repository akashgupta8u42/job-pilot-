package com.jobpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.util.HashUtils;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AiJobAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AiJobAnalysisService.class);
    public static final String CACHE_KEY_PREFIX = "job:ai:";
    public static final Duration CACHE_TTL = Duration.ofHours(24);

    private final AiClient aiClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public JobRequirementsResult extractJobRequirementsCached(String rawJobDescription) {
        String textHash = HashUtils.sha256Hex(rawJobDescription);
        String cacheKey = CACHE_KEY_PREFIX + textHash;

        try {
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null && !cachedJson.isBlank()) {
                log.info("Redis cache hit for job AI requirements extraction with key: {}", cacheKey);
                return objectMapper.readValue(cachedJson, JobRequirementsResult.class);
            }
        } catch (Exception e) {
            log.warn("Failed to read from Redis cache for key {}: {}. Proceeding to direct AI extraction.", cacheKey, e.getMessage());
        }

        log.info("Redis cache miss for key: {}. Executing AI job requirements extraction.", cacheKey);
        JobRequirementsResult result = aiClient.extractJobRequirements(rawJobDescription);

        try {
            String jsonResult = objectMapper.writeValueAsString(result);
            redisTemplate.opsForValue().set(cacheKey, jsonResult, CACHE_TTL);
            log.debug("Stored job AI requirements in Redis cache with key: {} and TTL 24h", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to write job AI requirements to Redis cache for key {}: {}", cacheKey, e.getMessage());
        }

        return result;
    }

    public void evictCache(String rawJobDescription) {
        if (rawJobDescription == null || rawJobDescription.isBlank()) {
            return;
        }
        String textHash = HashUtils.sha256Hex(rawJobDescription);
        String cacheKey = CACHE_KEY_PREFIX + textHash;
        try {
            redisTemplate.delete(cacheKey);
            log.info("Evicted job AI requirements cache key: {}", cacheKey);
        } catch (Exception e) {
            log.warn("Failed to evict Redis cache key {}: {}", cacheKey, e.getMessage());
        }
    }
}
