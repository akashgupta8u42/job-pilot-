package com.jobpilot.ai;

import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.ai.ResumeAnalysisResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MockAiClientTest {

    private MockAiClientImpl mockAiClient;

    @BeforeEach
    void setUp() {
        mockAiClient = new MockAiClientImpl();
    }

    @Test
    @DisplayName("Should extract structured skills, summary, highlights, and suggestions from resume")
    void shouldAnalyzeResumeCorrectly() {
        String resumeText = """
                Alex Rivera
                alex.rivera@example.com | San Francisco, CA
                
                Professional Summary:
                Senior Full Stack Software Engineer with 4+ years of experience designing high-throughput distributed systems and cloud applications.
                
                Technical Skills:
                Languages: Java, TypeScript, SQL, Python
                Frameworks: Spring Boot, React, Hibernate, Next.js
                Databases: PostgreSQL, Redis, MongoDB
                Cloud & DevOps: Docker, Kubernetes, AWS, Git, CI/CD
                
                Experience:
                • Built distributed microservices handling 15,000 requests/second using Spring Boot and Kafka
                • Developed responsive analytics portal with React, TypeScript, and Tailwind CSS
                • Optimized PostgreSQL queries reducing latency by 40%
                • Automated deployments using Docker and GitHub Actions CI/CD
                """;

        ResumeAnalysisResult result = mockAiClient.analyzeResume(resumeText);

        assertThat(result).isNotNull();
        assertThat(result.summary()).contains("Software Engineer");

        // Skills categorization
        assertThat(result.skills().languages()).contains("Java", "TypeScript", "SQL", "Python");
        assertThat(result.skills().frameworks()).contains("Spring Boot", "React", "Hibernate", "Next.js");
        assertThat(result.skills().databases()).contains("PostgreSQL", "Redis", "MongoDB");
        assertThat(result.skills().toolsAndCloud()).contains("Docker", "Kubernetes", "AWS", "Git", "CI/CD");

        // Highlights & Strengths
        assertThat(result.experienceHighlights()).isNotEmpty();
        assertThat(result.experienceHighlights().get(0)).contains("Built distributed microservices");
        assertThat(result.strengths()).isNotEmpty();
        assertThat(result.improvementAreas()).isNotEmpty();
    }

    @Test
    @DisplayName("Should safely handle empty and blank resume text")
    void shouldHandleEmptyResumeText() {
        ResumeAnalysisResult result = mockAiClient.analyzeResume("");
        assertThat(result).isNotNull();
        assertThat(result.skills().languages()).isEmpty();
        assertThat(result.summary()).isNotEmpty();
    }

    @Test
    @DisplayName("Should extract job requirements deterministically")
    void shouldExtractJobRequirements() {
        String jobDescription = """
                Senior Java Developer - Acme Corp
                We are looking for a Senior Java Developer with strong Spring Boot, PostgreSQL, and Docker experience.
                Experience with AWS and Kubernetes is a plus.
                """;

        JobRequirementsResult reqs = mockAiClient.extractJobRequirements(jobDescription);

        assertThat(reqs).isNotNull();
        assertThat(reqs.title()).contains("Senior");
        assertThat(reqs.requiredSkills()).contains("Java", "Spring Boot", "PostgreSQL");
    }

    @Test
    @DisplayName("Should compute match score and identify skill gaps")
    void shouldMatchResumeToJob() {
        String resume = "Experienced Java developer with Spring Boot, SQL, and Docker.";
        String job = "Seeking Senior Java Engineer with Spring Boot, Docker, and Kubernetes.";

        JobMatchResult match = mockAiClient.matchResumeToJob(resume, job);

        assertThat(match).isNotNull();
        assertThat(match.overallScore()).isGreaterThan(0);
        assertThat(match.matchedSkills()).contains("Java", "Spring Boot", "Docker");
        assertThat(match.missingSkills()).contains("Kubernetes");
        assertThat(match.tailoringSuggestions()).isNotEmpty();
    }
}
