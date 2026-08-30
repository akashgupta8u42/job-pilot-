package com.jobpilot.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Component("geminiAiClient")
public class GeminiAiClientImpl implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiAiClientImpl.class);

    private final String apiKey;
    private final String model;
    private final String baseUrl;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final MockAiClientImpl fallbackClient;

    public GeminiAiClientImpl(
            @Value("${jobpilot.ai.gemini.api-key:}") String apiKey,
            @Value("${jobpilot.ai.gemini.model:gemini-1.5-flash}") String model,
            @Value("${jobpilot.ai.gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            MockAiClientImpl fallbackClient
    ) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.model = model;
        this.baseUrl = baseUrl;
        this.objectMapper = objectMapper;
        this.fallbackClient = fallbackClient;
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public ResumeAnalysisResult analyzeResume(String rawResumeText) {
        if (!StringUtils.hasText(apiKey)) {
            log.debug("Gemini API key not configured, using fallback Mock AI client");
            return fallbackClient.analyzeResume(rawResumeText);
        }

        try {
            String prompt = """
                    You are an expert technical recruiter and resume analyst.
                    Extract structured JSON from the given resume text strictly adhering to this JSON format:
                    {
                      "summary": "Concise 2-3 sentence professional summary",
                      "skills": {
                        "languages": ["Java", "TypeScript", ...],
                        "frameworks": ["Spring Boot", "React", ...],
                        "databases": ["PostgreSQL", "Redis", ...],
                        "toolsAndCloud": ["Docker", "AWS", "Git", ...]
                      },
                      "experienceHighlights": ["Key project accomplishment 1", "Key project accomplishment 2"],
                      "strengths": ["Core technical advantage 1", "Core technical advantage 2"],
                      "improvementAreas": ["Actionable critique 1", "Actionable critique 2"]
                    }
                    
                    Resume Text:
                    """ + rawResumeText;

            Map<String, Object> requestPayload = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    ),
                    "generationConfig", Map.of("responseMimeType", "application/json")
            );

            String responseBody = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models/{model}:generateContent")
                            .queryParam("key", apiKey)
                            .build(model))
                    .body(requestPayload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();

            return objectMapper.readValue(text, ResumeAnalysisResult.class);
        } catch (Exception e) {
            log.warn("Gemini resume analysis failed ({}). Falling back to Mock AI client.", e.getMessage());
            return fallbackClient.analyzeResume(rawResumeText);
        }
    }

    @Override
    public JobRequirementsResult extractJobRequirements(String rawJobDescription) {
        if (!StringUtils.hasText(apiKey)) {
            return fallbackClient.extractJobRequirements(rawJobDescription);
        }

        try {
            String prompt = """
                    Extract structured job requirements JSON adhering to this schema:
                    {
                      "title": "Job Title",
                      "requiredSkills": ["Skill 1", "Skill 2"],
                      "niceToHaveSkills": ["Skill 3"],
                      "experienceLevel": "Entry / Mid / Senior",
                      "responsibilities": ["Responsibility 1"],
                      "qualifications": ["Qualification 1"]
                    }
                    
                    Job Description:
                    """ + rawJobDescription;

            Map<String, Object> requestPayload = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    ),
                    "generationConfig", Map.of("responseMimeType", "application/json")
            );

            String responseBody = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models/{model}:generateContent")
                            .queryParam("key", apiKey)
                            .build(model))
                    .body(requestPayload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();

            return objectMapper.readValue(text, JobRequirementsResult.class);
        } catch (Exception e) {
            log.warn("Gemini job extraction failed ({}). Falling back to Mock AI client.", e.getMessage());
            return fallbackClient.extractJobRequirements(rawJobDescription);
        }
    }

    @Override
    public JobMatchResult matchResumeToJob(String rawResumeText, String rawJobDescription) {
        if (!StringUtils.hasText(apiKey)) {
            return fallbackClient.matchResumeToJob(rawResumeText, rawJobDescription);
        }

        try {
            String prompt = """
                    Compare candidate resume against target job description and return JSON adhering to:
                    {
                      "overallScore": 85,
                      "matchGrade": "EXCELLENT|STRONG|MODERATE|WEAK",
                      "matchedSkills": ["Java", "Spring Boot"],
                      "missingSkills": ["Kubernetes"],
                      "experienceRelevanceScore": 85,
                      "skillScore": 80,
                      "tailoringSuggestions": ["Suggestion 1", "Suggestion 2"]
                    }
                    
                    Resume:
                    """ + rawResumeText + "\n\nJob Description:\n" + rawJobDescription;

            Map<String, Object> requestPayload = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(Map.of("text", prompt)))
                    ),
                    "generationConfig", Map.of("responseMimeType", "application/json")
            );

            String responseBody = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models/{model}:generateContent")
                            .queryParam("key", apiKey)
                            .build(model))
                    .body(requestPayload)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String text = root.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText();

            return objectMapper.readValue(text, JobMatchResult.class);
        } catch (Exception e) {
            log.warn("Gemini matching failed ({}). Falling back to Mock AI client.", e.getMessage());
            return fallbackClient.matchResumeToJob(rawResumeText, rawJobDescription);
        }
    }
}
