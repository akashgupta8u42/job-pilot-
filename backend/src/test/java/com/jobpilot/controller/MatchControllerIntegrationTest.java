package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.match.MatchAnalysisRequest;
import com.jobpilot.dto.match.MatchDetailResponse;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import com.jobpilot.service.MatchingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class MatchControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ResumeJobMatchRepository matchRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private User user1;
    private String token1;
    private Resume resume1;
    private Job job1;

    private User user2;
    private String token2;

    @BeforeEach
    void setUp() {
        matchRepository.deleteAll();
        resumeRepository.deleteAll();
        jobRepository.deleteAll();
        userRepository.deleteAll();

        user1 = userRepository.save(User.builder()
                .email("match.user1@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("Match")
                .lastName("User1")
                .role(Role.ROLE_USER)
                .build());
        token1 = jwtTokenProvider.generateAccessToken(user1.getId(), user1.getEmail(), user1.getRole().name());

        resume1 = resumeRepository.save(Resume.builder()
                .user(user1)
                .fileName("alex_resume.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("path/alex_resume.pdf")
                .rawText("Senior Java Developer with Spring Boot, PostgreSQL, Docker, and AWS.")
                .parsedData("{\"skills\":{\"languages\":[\"Java\"],\"frameworks\":[\"Spring Boot\"],\"databases\":[\"PostgreSQL\"],\"toolsAndCloud\":[\"Docker\",\"AWS\"]}}")
                .isPrimary(true)
                .build());

        job1 = jobRepository.save(Job.builder()
                .user(user1)
                .title("Senior Backend Developer")
                .company("CloudTech")
                .rawDescription("Senior Java Developer with Spring Boot, PostgreSQL, Docker, and Kubernetes.")
                .parsedSkills("[\"Java\",\"Spring Boot\",\"PostgreSQL\",\"Docker\",\"Kubernetes\"]")
                .build());

        user2 = userRepository.save(User.builder()
                .email("match.user2@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("Match")
                .lastName("User2")
                .role(Role.ROLE_USER)
                .build());
        token2 = jwtTokenProvider.generateAccessToken(user2.getId(), user2.getEmail(), user2.getRole().name());
    }

    @Test
    @DisplayName("Should execute hybrid matching, populate Redis cache, and persist result in database")
    void shouldAnalyzeAndPersistMatch() throws Exception {
        MatchAnalysisRequest request = new MatchAnalysisRequest(resume1.getId(), job1.getId());

        MvcResult result = mockMvc.perform(post("/api/v1/matches/analyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.matchScore").isNumber())
                .andExpect(jsonPath("$.matchGrade").isNotEmpty())
                .andExpect(jsonPath("$.matchedSkills").isArray())
                .andExpect(jsonPath("$.missingSkills").isArray())
                .andExpect(jsonPath("$.suggestions").isArray())
                .andReturn();

        MatchDetailResponse response = objectMapper.readValue(result.getResponse().getContentAsString(), MatchDetailResponse.class);

        assertThat(response.matchedSkills()).contains("Java", "Spring Boot", "PostgreSQL", "Docker");
        assertThat(response.missingSkills()).contains("Kubernetes");
        assertThat(response.matchScore()).isGreaterThan(0).isLessThanOrEqualTo(100);

        // Verify Redis cache key
        String cacheKey = MatchingServiceImpl.buildMatchCacheKey(resume1.getId(), job1.getId());
        String cachedJson = redisTemplate.opsForValue().get(cacheKey);
        assertThat(cachedJson).isNotNull();
        assertThat(cachedJson).contains("Kubernetes");

        // Verify Database persistence
        assertThat(matchRepository.findByResumeIdAndJobId(resume1.getId(), job1.getId())).isPresent();

        // 2. Query match by ID
        mockMvc.perform(get("/api/v1/matches/" + response.id())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchScore").value(response.matchScore()));

        // 3. Query match history
        mockMvc.perform(get("/api/v1/matches?jobId=" + job1.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Should update existing match record upon recalculation rather than duplicating")
    void shouldUpdateExistingMatchOnRecalculate() throws Exception {
        MatchAnalysisRequest request = new MatchAnalysisRequest(resume1.getId(), job1.getId());

        // First analysis
        mockMvc.perform(post("/api/v1/matches/analyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        assertThat(matchRepository.findAll()).hasSize(1);

        // Invalidate Redis cache to simulate recalculation
        redisTemplate.delete(MatchingServiceImpl.buildMatchCacheKey(resume1.getId(), job1.getId()));

        // Second analysis
        mockMvc.perform(post("/api/v1/matches/analyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        // Verify still only 1 record exists in DB
        assertThat(matchRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("Should enforce multi-tenancy isolation for matching endpoints")
    void shouldEnforceMultiTenancyIsolation() throws Exception {
        // User 2 attempts to match User 1's resume and job
        MatchAnalysisRequest request = new MatchAnalysisRequest(resume1.getId(), job1.getId());

        mockMvc.perform(post("/api/v1/matches/analyze")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
}
