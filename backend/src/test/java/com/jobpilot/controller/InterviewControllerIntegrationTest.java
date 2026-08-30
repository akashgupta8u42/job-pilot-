package com.jobpilot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.dto.interview.CreateInterviewRequest;
import com.jobpilot.dto.interview.UpdateInterviewRequest;
import com.jobpilot.model.Application;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.InterviewRepository;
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

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class InterviewControllerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private User user1;
    private String token1;

    private User user2;
    private String token2;

    private Application app1;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        applicationRepository.deleteAll();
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

        Job job1 = jobRepository.save(Job.builder()
                .user(user1)
                .title("Software Engineer")
                .company("Acme Corp")
                .rawDescription("Java, Spring Boot")
                .build());

        app1 = applicationRepository.save(Application.builder()
                .user(user1)
                .job(job1)
                .status(ApplicationStatus.INTERVIEWING)
                .build());
    }

    @Test
    @DisplayName("POST /api/v1/applications/{appId}/interviews - Should schedule interview round")
    void shouldScheduleInterviewSuccessfully() throws Exception {
        CreateInterviewRequest request = new CreateInterviewRequest(
                "Technical Coding",
                InterviewType.TECHNICAL,
                OffsetDateTime.now().plusDays(2),
                60,
                "Jane Doe",
                "https://meet.google.com/xyz-abcd-efg",
                "Prepare live coding environment"
        );

        mockMvc.perform(post("/api/v1/applications/" + app1.getId() + "/interviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.applicationId").value(app1.getId().toString()))
                .andExpect(jsonPath("$.roundName").value("Technical Coding"))
                .andExpect(jsonPath("$.interviewType").value("TECHNICAL"))
                .andExpect(jsonPath("$.durationMinutes").value(60));

        assertThat(interviewRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("GET /api/v1/applications/{appId}/interviews - Should list all interview rounds for application")
    void shouldListInterviewsByApplication() throws Exception {
        interviewRepository.save(Interview.builder()
                .application(app1)
                .roundName("Round 1: Screening")
                .interviewType(InterviewType.HR_SCREEN)
                .scheduledAt(OffsetDateTime.now().plusDays(1))
                .durationMinutes(30)
                .build());

        interviewRepository.save(Interview.builder()
                .application(app1)
                .roundName("Round 2: System Design")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .scheduledAt(OffsetDateTime.now().plusDays(3))
                .durationMinutes(60)
                .build());

        mockMvc.perform(get("/api/v1/applications/" + app1.getId() + "/interviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].roundName").value("Round 1: Screening"))
                .andExpect(jsonPath("$[1].roundName").value("Round 2: System Design"));
    }

    @Test
    @DisplayName("PUT /api/v1/interviews/{id} - Should update interview details")
    void shouldUpdateInterview() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .application(app1)
                .roundName("Round 1: Screening")
                .interviewType(InterviewType.HR_SCREEN)
                .scheduledAt(OffsetDateTime.now().plusDays(1))
                .durationMinutes(30)
                .build());

        UpdateInterviewRequest request = new UpdateInterviewRequest(
                "Round 1: HR & Behavioral",
                InterviewType.BEHAVIORAL,
                OffsetDateTime.now().plusDays(2),
                45,
                "Jane Doe & Alex Smith",
                "https://meet.google.com/new-link",
                "Updated duration to 45m"
        );

        mockMvc.perform(put("/api/v1/interviews/" + interview.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roundName").value("Round 1: HR & Behavioral"))
                .andExpect(jsonPath("$.interviewType").value("BEHAVIORAL"))
                .andExpect(jsonPath("$.durationMinutes").value(45));
    }

    @Test
    @DisplayName("DELETE /api/v1/interviews/{id} - Should delete interview round")
    void shouldDeleteInterview() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .application(app1)
                .roundName("Round 1: Screening")
                .interviewType(InterviewType.HR_SCREEN)
                .scheduledAt(OffsetDateTime.now().plusDays(1))
                .durationMinutes(30)
                .build());

        mockMvc.perform(delete("/api/v1/interviews/" + interview.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token1))
                .andExpect(status().isNoContent());

        assertThat(interviewRepository.findById(interview.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cross-user isolation: User 2 cannot access or mutate User 1's interview (404)")
    void shouldEnforceInterviewCrossUserIsolation() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .application(app1)
                .roundName("Round 1: Screening")
                .interviewType(InterviewType.HR_SCREEN)
                .scheduledAt(OffsetDateTime.now().plusDays(1))
                .durationMinutes(30)
                .build());

        mockMvc.perform(get("/api/v1/applications/" + app1.getId() + "/interviews")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2))
                .andExpect(status().isNotFound());

        UpdateInterviewRequest request = new UpdateInterviewRequest(
                "Hacked",
                InterviewType.TECHNICAL,
                OffsetDateTime.now().plusDays(1),
                30,
                null,
                null,
                null
        );

        mockMvc.perform(put("/api/v1/interviews/" + interview.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }
}
