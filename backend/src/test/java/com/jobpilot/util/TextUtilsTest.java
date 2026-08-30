package com.jobpilot.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextUtilsTest {

    @Test
    @DisplayName("Should clean control characters and normalize newlines")
    void shouldCleanControlCharactersAndNormalizeNewlines() {
        String raw = "Line 1\r\n\r\n\r\nLine 2\0\u0007\t   \n\n\n\nLine 3";
        String cleaned = TextUtils.cleanText(raw);

        assertThat(cleaned).doesNotContain("\0");
        assertThat(cleaned).doesNotContain("\u0007");
        assertThat(cleaned).doesNotContain("\r");
        assertThat(cleaned).doesNotContain("\n\n\n");
        assertThat(cleaned).isEqualTo("Line 1\n\nLine 2\n\nLine 3");
    }

    @Test
    @DisplayName("Should preserve bullet points and formatting")
    void shouldPreserveBulletPoints() {
        String raw = "Summary:\n• Built microservices using Spring Boot\n- Configured PostgreSQL and Redis\n* Deployed to AWS";
        String cleaned = TextUtils.cleanText(raw);

        assertThat(cleaned).contains("• Built microservices using Spring Boot");
        assertThat(cleaned).contains("- Configured PostgreSQL and Redis");
        assertThat(cleaned).contains("* Deployed to AWS");
    }

    @Test
    @DisplayName("Should handle null and empty text")
    void shouldHandleNullAndEmpty() {
        assertThat(TextUtils.cleanText(null)).isEmpty();
        assertThat(TextUtils.cleanText("   ")).isEmpty();
    }
}
