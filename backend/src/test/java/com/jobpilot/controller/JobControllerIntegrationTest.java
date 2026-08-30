package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.job.CreateJobRequest;
import com.jobpilot.dto.job.JobResponse;
import com.jobpilot.dto.job.UpdateJobRequest;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class JobControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User user1;
    private String token1;

    private User user2;
    private String token2;

    @BeforeEach
    void setUp() {
        jobRepository.deleteAll();
        userRepository.deleteAll();

        user1 = userRepository.save(User.builder()
                .email("user1@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("One")
                .role(Role.ROLE_USER)
                .build());
        token1 = jwtTokenProvider.generateAccessToken(user1.getId(), user1.getEmail(), user1.getRole().name());

        user2 = userRepository.save(User.builder()
                .email("user2@example.com")
                .passwordHash("$2a$12$dummyHash...")
                .firstName("User")
                .lastName("Two")
                .role(Role.ROLE_USER)
                .build());
        token2 = jwtTokenProvider.generateAccessToken(user2.getId(), user2.getEmail(), user2.getRole().name());
    }

    @Test
    @DisplayName("Should create job posting and parse required skills")
    void shouldCreateJob() throws Exception {
        CreateJobRequest request = new CreateJobRequest(
                "Senior Java Engineer",
                "Acme Corp",
                "San Francisco, CA",
                EmploymentType.FULL_TIME,
                WorkMode.REMOTE,
                "$140k - $180k",
                "https://acme.example.com/jobs/1",
                "We need a Senior Java Engineer with Spring Boot and PostgreSQL experience."
        );

        MvcResult result = mockMvc.perform(post("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.title").value("Senior Java Engineer"))
                .andExpect(jsonPath("$.parsedSkills").isNotEmpty())
                .andReturn();

        JobResponse response = objectMapper.readValue(result.getResponse().getContentAsString(), JobResponse.class);
        assertThat(response.parsedSkills()).contains("Java");
    }

    @Test
    @DisplayName("Should list and filter user jobs with pagination")
    void shouldListAndFilterJobs() throws Exception {
        jobRepository.save(Job.builder()
                .user(user1)
                .title("Backend Engineer")
                .company("Acme Corp")
                .workMode(WorkMode.REMOTE)
                .employmentType(EmploymentType.FULL_TIME)
                .rawDescription("Java & Spring Boot")
                .build());

        jobRepository.save(Job.builder()
                .user(user1)
                .title("Frontend Developer")
                .company("Beta LLC")
                .workMode(WorkMode.ONSITE)
                .employmentType(EmploymentType.FULL_TIME)
                .rawDescription("React & TypeScript")
                .build());

        // 1. List all jobs for user 1
        mockMvc.perform(get("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // 2. Filter by search query & workMode
        mockMvc.perform(get("/api/v1/jobs?query=Backend&workMode=REMOTE")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Backend Engineer"));
    }

    @Test
    @DisplayName("Should get, update, and delete job by ID")
    void shouldPerformCrudLifecycle() throws Exception {
        Job job = jobRepository.save(Job.builder()
                .user(user1)
                .title("Initial Title")
                .company("Initial Company")
                .workMode(WorkMode.REMOTE)
                .employmentType(EmploymentType.FULL_TIME)
                .rawDescription("Initial Java description")
                .build());

        // Get by ID
        mockMvc.perform(get("/api/v1/jobs/" + job.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Initial Title"));

        // Update
        UpdateJobRequest updateRequest = new UpdateJobRequest(
                "Updated Title",
                "Updated Company",
                "Remote",
                EmploymentType.FULL_TIME,
                WorkMode.REMOTE,
                "$160k",
                "https://updated.com",
                "Updated description with Spring Boot and Docker"
        );

        mockMvc.perform(put("/api/v1/jobs/" + job.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Title"));

        // Delete
        mockMvc.perform(delete("/api/v1/jobs/" + job.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isNoContent());

        assertThat(jobRepository.findById(job.getId())).isEmpty();
    }

    @Test
    @DisplayName("Should return 400 Bad Request when job creation validation fails")
    void shouldReturnBadRequestOnValidationFailure() throws Exception {
        CreateJobRequest invalid = new CreateJobRequest("", "", null, null, null, null, null, "");

        mockMvc.perform(post("/api/v1/jobs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 401 Unauthorized for unauthenticated requests")
    void shouldReturnUnauthorizedWhenNoToken() throws Exception {
        mockMvc.perform(get("/api/v1/jobs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should enforce multi-tenancy isolation (404 when accessing another user's job)")
    void shouldEnforceUserIsolation() throws Exception {
        Job user1Job = jobRepository.save(Job.builder()
                .user(user1)
                .title("User 1 Secret Job")
                .company("Confidential")
                .rawDescription("Secret description")
                .build());

        // User 2 attempts to get User 1's job
        mockMvc.perform(get("/api/v1/jobs/" + user1Job.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isNotFound());
    }
}
