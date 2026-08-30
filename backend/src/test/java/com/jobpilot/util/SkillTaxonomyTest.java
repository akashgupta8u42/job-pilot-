package com.jobpilot.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SkillTaxonomyTest {

    @Test
    @DisplayName("Should detect Java without false positives on JavaScript")
    void shouldDifferentiateJavaAndJavaScript() {
        String text1 = "Developed backend applications using Java 21 and Spring.";
        String text2 = "Built interactive web UI with JavaScript and HTML5.";

        assertThat(SkillTaxonomy.containsSkill(text1, "Java")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text1, "JavaScript")).isFalse();

        assertThat(SkillTaxonomy.containsSkill(text2, "Java")).isFalse();
        assertThat(SkillTaxonomy.containsSkill(text2, "JavaScript")).isTrue();
    }

    @Test
    @DisplayName("Should detect Spring Boot and Spring framework correctly")
    void shouldDetectSpringVariants() {
        String text = "Implemented REST APIs with Spring Boot and PostgreSQL.";
        assertThat(SkillTaxonomy.containsSkill(text, "Spring Boot")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text, "PostgreSQL")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text, "Docker")).isFalse();
    }

    @Test
    @DisplayName("Should detect cloud and devops tools")
    void shouldDetectCloudAndDevops() {
        String text = "Deployed containerized services with Docker and Kubernetes to AWS using CI/CD pipelines.";
        assertThat(SkillTaxonomy.containsSkill(text, "Docker")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text, "Kubernetes")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text, "AWS")).isTrue();
        assertThat(SkillTaxonomy.containsSkill(text, "CI/CD")).isTrue();
    }

    @Test
    @DisplayName("Should handle null or empty text gracefully")
    void shouldHandleNullOrEmpty() {
        assertThat(SkillTaxonomy.containsSkill(null, "Java")).isFalse();
        assertThat(SkillTaxonomy.containsSkill("", "Java")).isFalse();
    }
}
