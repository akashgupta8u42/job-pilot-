package com.jobpilot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.ai.AiClient;
import com.jobpilot.dto.ai.JobMatchResult;
import com.jobpilot.dto.match.MatchAnalysisRequest;
import com.jobpilot.dto.match.MatchDetailResponse;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.ResumeJobMatch;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ResumeJobMatchRepository matchRepository;

    @Mock
    private AiClient aiClient;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private MatchingServiceImpl matchingService;

    private ObjectMapper objectMapper;
    private UUID userId;
    private UserPrincipal principal;
    private User user;
    private UUID resumeId;
    private UUID jobId;
    private Resume resume;
    private Job job;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        ReflectionTestUtils.setField(matchingService, "objectMapper", objectMapper);

        userId = UUID.randomUUID();
        principal = new UserPrincipal(userId, "test@example.com", "pw", Role.ROLE_USER, Collections.emptyList());
        user = User.builder().email("test@example.com").role(Role.ROLE_USER).build();
        ReflectionTestUtils.setField(user, "id", userId);

        resumeId = UUID.randomUUID();
        resume = Resume.builder()
                .user(user)
                .fileName("resume.pdf")
                .rawText("Senior Java Developer with Spring Boot, PostgreSQL, Docker, AWS experience for 5+ years.")
                .parsedData("{\"skills\":{\"languages\":[\"Java\"],\"frameworks\":[\"Spring Boot\"],\"databases\":[\"PostgreSQL\"],\"toolsAndCloud\":[\"Docker\",\"AWS\"]}}")
                .build();
        ReflectionTestUtils.setField(resume, "id", resumeId);

        jobId = UUID.randomUUID();
        job = Job.builder()
                .user(user)
                .title("Senior Java Engineer")
                .company("Acme")
                .rawDescription("Senior Java Developer with Spring Boot, PostgreSQL, Docker, Kubernetes.")
                .parsedSkills("[\"Java\", \"Spring Boot\", \"PostgreSQL\", \"Docker\", \"Kubernetes\"]")
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);
    }

    @Test
    @DisplayName("Should calculate exact hybrid 50/35/15 score, identify matched and missing skills, and persist match")
    void shouldCalculateExactHybridScore() {
        // Required skills: 5 [Java, Spring Boot, PostgreSQL, Docker, Kubernetes]
        // Candidate skills: [Java, Spring Boot, PostgreSQL, Docker, AWS]
        // Matched: 4 (Java, Spring Boot, PostgreSQL, Docker) -> S_overlap = (4/5)*100 = 80.0
        // S component (50%): 0.50 * 80.0 = 40.0
        // AI context C: 80 -> C component (35%): 0.35 * 80 = 28.0
        // Seniority E (Senior job + Senior resume): 90 -> E component (15%): 0.15 * 90 = 13.5
        // Total raw: 40.0 + 28.0 + 13.5 = 81.5 -> round = 82 (STRONG)

        JobMatchResult aiResult = new JobMatchResult(
                82,
                "STRONG",
                List.of("Java", "Spring Boot", "PostgreSQL", "Docker"),
                List.of("Kubernetes"),
                80,
                80,
                List.of("Highlight Kubernetes orchestration projects.")
        );

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));
        when(aiClient.matchResumeToJob(anyString(), anyString())).thenReturn(aiResult);
        when(matchRepository.findByResumeIdAndJobId(resumeId, jobId)).thenReturn(Optional.empty());

        ResumeJobMatch savedMatch = ResumeJobMatch.builder()
                .resume(resume)
                .job(job)
                .matchScore(82)
                .matchedSkills("[\"Java\",\"Spring Boot\",\"PostgreSQL\",\"Docker\"]")
                .missingSkills("[\"Kubernetes\"]")
                .suggestions("[\"Highlight Kubernetes orchestration projects.\"]")
                .build();
        ReflectionTestUtils.setField(savedMatch, "id", UUID.randomUUID());
        when(matchRepository.save(any(ResumeJobMatch.class))).thenReturn(savedMatch);

        MatchAnalysisRequest request = new MatchAnalysisRequest(resumeId, jobId);
        MatchDetailResponse response = matchingService.analyzeMatch(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.matchScore()).isEqualTo(82);
        assertThat(response.matchGrade()).isEqualTo("STRONG");
        assertThat(response.matchedSkills()).contains("Java", "Spring Boot", "PostgreSQL", "Docker");
        assertThat(response.missingSkills()).contains("Kubernetes");
        assertThat(response.suggestions()).isNotEmpty();
        verify(matchRepository).save(any(ResumeJobMatch.class));
    }

    @Test
    @DisplayName("Should update existing match rather than creating duplicate")
    void shouldUpdateExistingMatch() {
        ResumeJobMatch existingMatch = ResumeJobMatch.builder()
                .resume(resume)
                .job(job)
                .matchScore(50)
                .build();
        UUID matchId = UUID.randomUUID();
        ReflectionTestUtils.setField(existingMatch, "id", matchId);

        JobMatchResult aiResult = new JobMatchResult(85, "EXCELLENT", List.of("Java"), List.of(), 85, 90, List.of());

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));
        when(aiClient.matchResumeToJob(anyString(), anyString())).thenReturn(aiResult);
        when(matchRepository.findByResumeIdAndJobId(resumeId, jobId)).thenReturn(Optional.of(existingMatch));
        when(matchRepository.save(existingMatch)).thenReturn(existingMatch);

        MatchAnalysisRequest request = new MatchAnalysisRequest(resumeId, jobId);
        MatchDetailResponse response = matchingService.analyzeMatch(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(matchId);
        verify(matchRepository).save(existingMatch);
    }

    @Test
    @DisplayName("Should return cached match result on Redis cache hit")
    void shouldReturnCachedMatchResult() throws Exception {
        MatchDetailResponse cachedResponse = new MatchDetailResponse(
                UUID.randomUUID(),
                resumeId,
                jobId,
                95,
                "EXCELLENT",
                List.of("Java", "Spring Boot"),
                List.of(),
                List.of("Great match"),
                95,
                100,
                null
        );

        ResumeJobMatch existingMatch = ResumeJobMatch.builder().resume(resume).job(job).matchScore(95).build();

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(MatchingServiceImpl.buildMatchCacheKey(resumeId, jobId)))
                .thenReturn(objectMapper.writeValueAsString(cachedResponse));
        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));
        when(matchRepository.findByResumeIdAndJobId(resumeId, jobId)).thenReturn(Optional.of(existingMatch));

        MatchAnalysisRequest request = new MatchAnalysisRequest(resumeId, jobId);
        MatchDetailResponse response = matchingService.analyzeMatch(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.matchScore()).isEqualTo(95);
        assertThat(response.matchGrade()).isEqualTo("EXCELLENT");
        verify(aiClient, never()).matchResumeToJob(any(), any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when matching another user's resume or job")
    void shouldEnforceMultiTenancyIsolation() {
        UUID otherResumeId = UUID.randomUUID();
        when(resumeRepository.findByIdAndUserId(otherResumeId, userId)).thenReturn(Optional.empty());

        MatchAnalysisRequest request = new MatchAnalysisRequest(otherResumeId, jobId);

        assertThatThrownBy(() -> matchingService.analyzeMatch(request, principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Resume not found");
    }

    @Test
    @DisplayName("Should verify match grade boundaries correctly")
    void shouldVerifyGradeBoundaries() {
        assertThat(MatchDetailResponse.determineGrade(100)).isEqualTo("EXCELLENT");
        assertThat(MatchDetailResponse.determineGrade(85)).isEqualTo("EXCELLENT");
        assertThat(MatchDetailResponse.determineGrade(84)).isEqualTo("STRONG");
        assertThat(MatchDetailResponse.determineGrade(70)).isEqualTo("STRONG");
        assertThat(MatchDetailResponse.determineGrade(69)).isEqualTo("MODERATE");
        assertThat(MatchDetailResponse.determineGrade(50)).isEqualTo("MODERATE");
        assertThat(MatchDetailResponse.determineGrade(49)).isEqualTo("WEAK");
        assertThat(MatchDetailResponse.determineGrade(0)).isEqualTo("WEAK");
    }
}
