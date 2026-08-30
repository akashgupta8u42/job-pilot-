package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.application.CreateApplicationRequest;
import com.jobpilot.dto.application.UpdateApplicationRequest;
import com.jobpilot.dto.application.UpdateStatusRequest;
import com.jobpilot.model.Application;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeRepository;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ApplicationControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationTimelineRepository timelineRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User user1;
    private String token1;

    private User user2;
    private String token2;

    private Job job1;
    private Resume resume1;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        timelineRepository.deleteAll();
        applicationRepository.deleteAll();
        jobRepository.deleteAll();
        resumeRepository.deleteAll();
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

        job1 = jobRepository.save(Job.builder()
                .user(user1)
                .title("Software Engineer")
                .company("Acme Corp")
                .rawDescription("Java, Spring Boot, Postgres")
                .build());

        resume1 = resumeRepository.save(Resume.builder()
                .user(user1)
                .fileName("resume.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("path/to/resume.pdf")
                .rawText("Java developer")
                .build());
    }

    @Test
    @DisplayName("POST /api/v1/applications - Should create application and record timeline entry")
    void shouldCreateApplicationSuccessfully() throws Exception {
        CreateApplicationRequest request = new CreateApplicationRequest(
                job1.getId(),
                resume1.getId(),
                ApplicationStatus.WISHLIST,
                null,
                "$130,000",
                "Saved from job board"
        );

        mockMvc.perform(post("/api/v1/applications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.jobId").value(job1.getId().toString()))
                .andExpect(jsonPath("$.jobTitle").value("Software Engineer"))
                .andExpect(jsonPath("$.company").value("Acme Corp"))
                .andExpect(jsonPath("$.status").value("WISHLIST"));

        assertThat(applicationRepository.count()).isEqualTo(1);
        assertThat(timelineRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("GET /api/v1/applications - Should list and filter applications by status")
    void shouldListAndFilterApplications() throws Exception {
        Application app1 = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.WISHLIST)
                .build());

        Job job2 = jobRepository.save(Job.builder()
                .user(user1)
                .title("Frontend Engineer")
                .company("Beta Inc")
                .rawDescription("React, TypeScript")
                .build());

        Application app2 = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job2)
                .status(ApplicationStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .build());

        mockMvc.perform(get("/api/v1/applications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .param("status", "APPLIED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(app2.getId().toString()))
                .andExpect(jsonPath("$.content[0].status").value("APPLIED"));
    }

    @Test
    @DisplayName("GET /api/v1/applications/{id} - Should return application detail with timeline")
    void shouldGetApplicationDetailWithTimeline() throws Exception {
        CreateApplicationRequest request = new CreateApplicationRequest(
                job1.getId(),
                resume1.getId(),
                ApplicationStatus.WISHLIST,
                null,
                null,
                "Initial save"
        );

        String createRes = mockMvc.perform(post("/api/v1/applications")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        UUID appId = UUID.fromString(objectMapper.readTree(createRes).get("id").asText());

        mockMvc.perform(get("/api/v1/applications/" + appId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appId.toString()))
                .andExpect(jsonPath("$.job.title").value("Software Engineer"))
                .andExpect(jsonPath("$.timeline").isArray())
                .andExpect(jsonPath("$.timeline.length()").value(1))
                .andExpect(jsonPath("$.timeline[0].newStatus").value("WISHLIST"));
    }

    @Test
    @DisplayName("PATCH /api/v1/applications/{id}/status - Should transition status and record timeline")
    void shouldTransitionStatusSuccessfully() throws Exception {
        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.WISHLIST)
                .build());

        UpdateStatusRequest request = new UpdateStatusRequest(
                ApplicationStatus.APPLIED,
                "Submitted via website",
                OffsetDateTime.now()
        );

        mockMvc.perform(patch("/api/v1/applications/" + app.getId() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"));

        assertThat(timelineRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("PATCH /api/v1/applications/{id}/status - Should reject invalid transition with 400")
    void shouldRejectInvalidStatusTransition() throws Exception {
        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.OFFER)
                .build());

        UpdateStatusRequest request = new UpdateStatusRequest(
                ApplicationStatus.WISHLIST,
                "Illegal transition",
                OffsetDateTime.now()
        );

        mockMvc.perform(patch("/api/v1/applications/" + app.getId() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Invalid status transition from OFFER to WISHLIST")));
    }

    @Test
    @DisplayName("PUT /api/v1/applications/{id} - Should update metadata")
    void shouldUpdateApplicationMetadata() throws Exception {
        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.WISHLIST)
                .build());

        UpdateApplicationRequest request = new UpdateApplicationRequest(
                LocalDate.of(2026, 8, 20),
                "$150,000",
                "Updated recruiter notes"
        );

        mockMvc.perform(put("/api/v1/applications/" + app.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appliedDate").value("2026-08-20"))
                .andExpect(jsonPath("$.salaryOffered").value("$150,000"))
                .andExpect(jsonPath("$.notes").value("Updated recruiter notes"));
    }

    @Test
    @DisplayName("DELETE /api/v1/applications/{id} - Should delete application and cascade")
    void shouldDeleteApplication() throws Exception {
        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.WISHLIST)
                .build());

        mockMvc.perform(delete("/api/v1/applications/" + app.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isNoContent());

        assertThat(applicationRepository.findById(app.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cross-user isolation: User 2 cannot access User 1's application (404)")
    void shouldEnforceCrossUserIsolation() throws Exception {
        Application app = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.WISHLIST)
                .build());

        mockMvc.perform(get("/api/v1/applications/" + app.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Unauthenticated request should return 401 Unauthorized")
    void shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(get("/api/v1/applications"))
                .andExpect(status().isUnauthorized());
    }
}
