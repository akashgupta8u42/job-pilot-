package com.jobpilot.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import com.jobpilot.dto.ai.SkillsDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpenAiClientTest {

    @Mock
    private MockAiClientImpl fallbackClient;

    private ObjectMapper objectMapper;
    private RestClient.Builder restClientBuilder;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        restClientBuilder = RestClient.builder();
    }

    @Test
    @DisplayName("Should use fallback mock client when API key is not provided")
    void shouldUseFallbackWhenNoApiKey() {
        OpenAiClientImpl client = new OpenAiClientImpl(
                "",
                "gpt-4o-mini",
                "https://api.openai.com/v1",
                restClientBuilder,
                objectMapper,
                fallbackClient
        );

        ResumeAnalysisResult fallbackResult = new ResumeAnalysisResult(
                "Fallback summary",
                new SkillsDto(List.of("Java"), List.of(), List.of(), List.of()),
                List.of(),
                List.of(),
                List.of()
        );
        when(fallbackClient.analyzeResume(anyString())).thenReturn(fallbackResult);

        ResumeAnalysisResult result = client.analyzeResume("Sample resume text");

        assertThat(result).isNotNull();
        assertThat(result.summary()).isEqualTo("Fallback summary");
        verify(fallbackClient).analyzeResume("Sample resume text");
    }

    @Test
    @DisplayName("Should use fallback mock client when HTTP call fails")
    void shouldUseFallbackOnHttpFailure() {
        // Point to non-existent base URL to trigger fallback
        OpenAiClientImpl client = new OpenAiClientImpl(
                "dummy-api-key",
                "gpt-4o-mini",
                "http://localhost:59999/v1",
                restClientBuilder,
                objectMapper,
                fallbackClient
        );

        ResumeAnalysisResult fallbackResult = new ResumeAnalysisResult(
                "Fallback after error",
                SkillsDto.empty(),
                List.of(),
                List.of(),
                List.of()
        );
        when(fallbackClient.analyzeResume(anyString())).thenReturn(fallbackResult);

        ResumeAnalysisResult result = client.analyzeResume("Resume content");

        assertThat(result).isNotNull();
        assertThat(result.summary()).isEqualTo("Fallback after error");
        verify(fallbackClient).analyzeResume("Resume content");
    }
}
