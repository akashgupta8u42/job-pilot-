package com.jobpilot.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobpilot.ai.AiJobAnalysisService;
import com.jobpilot.dto.ai.JobRequirementsResult;
import com.jobpilot.dto.job.CreateJobRequest;
import com.jobpilot.dto.job.JobResponse;
import com.jobpilot.dto.job.UpdateJobRequest;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.model.Job;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AiJobAnalysisService aiJobAnalysisService;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private StringRedisTemplate redisTemplate;

    @InjectMocks
    private JobServiceImpl jobService;

    private UUID userId;
    private UserPrincipal principal;
    private User user;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        principal = new UserPrincipal(userId, "test@example.com", "pw", Role.ROLE_USER, Collections.emptyList());
        user = User.builder()
                .email("test@example.com")
                .firstName("Test")
                .lastName("User")
                .role(Role.ROLE_USER)
                .build();
        ReflectionTestUtils.setField(user, "id", userId);
    }

    @Test
    @DisplayName("Should create job with AI parsed skills")
    void shouldCreateJobSuccessfully() throws Exception {
        CreateJobRequest request = new CreateJobRequest(
                "Senior Java Engineer",
                "Acme Corp",
                "San Francisco, CA",
                EmploymentType.FULL_TIME,
                WorkMode.REMOTE,
                "$140,000 - $180,000",
                "https://acme.example.com/jobs/123",
                "Looking for a Senior Java Developer with Spring Boot and PostgreSQL experience."
        );

        JobRequirementsResult reqResult = new JobRequirementsResult(
                "Senior Java Engineer",
                List.of("Java", "Spring Boot"),
                List.of("PostgreSQL"),
                "Senior",
                List.of("Build APIs"),
                List.of("Degree")
        );

        UUID jobId = UUID.randomUUID();
        Job savedJob = Job.builder()
                .user(user)
                .title(request.title())
                .company(request.company())
                .location(request.location())
                .employmentType(request.employmentType())
                .workMode(request.workMode())
                .salaryRange(request.salaryRange())
                .jobUrl(request.jobUrl())
                .rawDescription(request.rawDescription())
                .parsedSkills("[\"Java\", \"Spring Boot\", \"PostgreSQL\"]")
                .build();
        ReflectionTestUtils.setField(savedJob, "id", jobId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(aiJobAnalysisService.extractJobRequirementsCached(request.rawDescription())).thenReturn(reqResult);
        when(objectMapper.writeValueAsString(any())).thenReturn("[\"Java\", \"Spring Boot\", \"PostgreSQL\"]");
        when(jobRepository.save(any(Job.class))).thenReturn(savedJob);

        JobResponse response = jobService.createJob(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(jobId);
        assertThat(response.title()).isEqualTo("Senior Java Engineer");
        assertThat(response.company()).isEqualTo("Acme Corp");
        assertThat(response.parsedSkills()).contains("Spring Boot");
        verify(jobRepository).save(any(Job.class));
    }

    @Test
    @DisplayName("Should search and paginate user jobs")
    void shouldSearchAndPaginateJobs() {
        Pageable pageable = PageRequest.of(0, 10);
        Job job = Job.builder()
                .user(user)
                .title("Full Stack Developer")
                .company("Beta Inc")
                .rawDescription("React and Node.js")
                .build();
        ReflectionTestUtils.setField(job, "id", UUID.randomUUID());

        when(jobRepository.searchJobs(userId, "Full", WorkMode.REMOTE, EmploymentType.FULL_TIME, pageable))
                .thenReturn(new PageImpl<>(List.of(job), pageable, 1));

        Page<JobResponse> result = jobService.getJobs(principal, "Full", WorkMode.REMOTE, EmploymentType.FULL_TIME, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).title()).isEqualTo("Full Stack Developer");
    }

    @Test
    @DisplayName("Should retrieve job by ID")
    void shouldGetJobById() {
        UUID jobId = UUID.randomUUID();
        Job job = Job.builder()
                .user(user)
                .title("Backend Engineer")
                .company("Acme")
                .rawDescription("Java & Kafka")
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));

        JobResponse response = jobService.getJobById(jobId, principal);

        assertThat(response).isNotNull();
        assertThat(response.title()).isEqualTo("Backend Engineer");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when job not found or not owned")
    void shouldThrowWhenJobNotFound() {
        UUID notFoundId = UUID.randomUUID();
        when(jobRepository.findByIdAndUserId(notFoundId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobService.getJobById(notFoundId, principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Job not found");
    }

    @Test
    @DisplayName("Should update job and re-extract skills if description changed")
    void shouldUpdateJobAndReExtractSkills() throws Exception {
        UUID jobId = UUID.randomUUID();
        Job existingJob = Job.builder()
                .user(user)
                .title("Old Title")
                .company("Old Company")
                .rawDescription("Old description")
                .parsedSkills("[\"OldSkill\"]")
                .build();
        ReflectionTestUtils.setField(existingJob, "id", jobId);

        UpdateJobRequest updateRequest = new UpdateJobRequest(
                "New Title",
                "New Company",
                "Remote",
                EmploymentType.FULL_TIME,
                WorkMode.REMOTE,
                "$150k",
                "https://new.example.com",
                "New description with Java and Docker"
        );

        JobRequirementsResult reqResult = new JobRequirementsResult(
                "New Title",
                List.of("Java", "Docker"),
                List.of(),
                "Mid",
                List.of(),
                List.of()
        );

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(existingJob));
        when(aiJobAnalysisService.extractJobRequirementsCached("New description with Java and Docker")).thenReturn(reqResult);
        when(objectMapper.writeValueAsString(any())).thenReturn("[\"Java\", \"Docker\"]");
        when(jobRepository.save(existingJob)).thenReturn(existingJob);

        JobResponse response = jobService.updateJob(jobId, updateRequest, principal);

        assertThat(response).isNotNull();
        assertThat(existingJob.getTitle()).isEqualTo("New Title");
        assertThat(existingJob.getParsedSkills()).contains("Docker");
        verify(aiJobAnalysisService).evictCache("Old description");
        verify(jobRepository).save(existingJob);
    }

    @Test
    @DisplayName("Should delete job and evict related caches")
    void shouldDeleteJob() {
        UUID jobId = UUID.randomUUID();
        Job job = Job.builder()
                .user(user)
                .title("Job to Delete")
                .rawDescription("Delete description")
                .build();
        ReflectionTestUtils.setField(job, "id", jobId);

        when(jobRepository.findByIdAndUserId(jobId, userId)).thenReturn(Optional.of(job));

        jobService.deleteJob(jobId, principal);

        verify(aiJobAnalysisService).evictCache("Delete description");
        verify(jobRepository).delete(job);
    }
}
