package com.jobpilot.ai;

import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class AiClientFactory implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(AiClientFactory.class);

    private final String provider;
    private final MockAiClientImpl mockAiClient;
    private final OpenAiClientImpl openAiClient;
    private final GeminiAiClientImpl geminiAiClient;

    public AiClientFactory(
            @Value("${jobpilot.ai.provider:mock}") String provider,
            MockAiClientImpl mockAiClient,
            OpenAiClientImpl openAiClient,
            GeminiAiClientImpl geminiAiClient
    ) {
        this.provider = provider != null ? provider.trim().toLowerCase() : "mock";
        this.mockAiClient = mockAiClient;
        this.openAiClient = openAiClient;
        this.geminiAiClient = geminiAiClient;
        log.info("Initialized AI Provider Factory with active provider: [{}]", this.provider);
    }

    public AiClient getClient() {
        return switch (provider) {
            case "openai" -> openAiClient;
            case "gemini" -> geminiAiClient;
            default -> mockAiClient;
        };
    }

    public String getActiveProviderName() {
        return provider;
    }

    @Override
    public ResumeAnalysisResult analyzeResume(String rawResumeText) {
        return getClient().analyzeResume(rawResumeText);
    }

    @Override
    public JobRequirementsResult extractJobRequirements(String rawJobDescription) {
        return getClient().extractJobRequirements(rawJobDescription);
    }

    @Override
    public JobMatchResult matchResumeToJob(String rawResumeText, String rawJobDescription) {
        return getClient().matchResumeToJob(rawResumeText, rawJobDescription);
    }
}
