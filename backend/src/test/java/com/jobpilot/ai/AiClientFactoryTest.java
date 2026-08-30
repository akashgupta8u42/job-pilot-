package com.jobpilot.ai;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class AiClientFactoryTest {

    @Mock
    private MockAiClientImpl mockAiClient;

    @Mock
    private OpenAiClientImpl openAiClient;

    @Mock
    private GeminiAiClientImpl geminiAiClient;

    @Test
    @DisplayName("Should select Mock AI Client when provider is 'mock' or unspecified")
    void shouldSelectMockProvider() {
        AiClientFactory factory1 = new AiClientFactory("mock", mockAiClient, openAiClient, geminiAiClient);
        assertThat(factory1.getClient()).isSameAs(mockAiClient);
        assertThat(factory1.getActiveProviderName()).isEqualTo("mock");

        AiClientFactory factory2 = new AiClientFactory(null, mockAiClient, openAiClient, geminiAiClient);
        assertThat(factory2.getClient()).isSameAs(mockAiClient);
    }

    @Test
    @DisplayName("Should select OpenAI Client when provider is 'openai'")
    void shouldSelectOpenAiProvider() {
        AiClientFactory factory = new AiClientFactory("openai", mockAiClient, openAiClient, geminiAiClient);
        assertThat(factory.getClient()).isSameAs(openAiClient);
        assertThat(factory.getActiveProviderName()).isEqualTo("openai");
    }

    @Test
    @DisplayName("Should select Gemini Client when provider is 'gemini'")
    void shouldSelectGeminiProvider() {
        AiClientFactory factory = new AiClientFactory("gemini", mockAiClient, openAiClient, geminiAiClient);
        assertThat(factory.getClient()).isSameAs(geminiAiClient);
        assertThat(factory.getActiveProviderName()).isEqualTo("gemini");
    }
}
