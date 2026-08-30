package com.jobpilot.integration;

import com.jobpilot.AbstractIntegrationTest;
import com.jobpilot.model.Application;
import com.jobpilot.model.ApplicationTimeline;
import com.jobpilot.model.Interview;
import com.jobpilot.model.Job;
import com.jobpilot.model.Resume;
import com.jobpilot.model.ResumeJobMatch;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.InterviewType;
import com.jobpilot.model.enums.Role;
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.repository.ApplicationRepository;
import com.jobpilot.repository.ApplicationTimelineRepository;
import com.jobpilot.repository.InterviewRepository;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.ResumeJobMatchRepository;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaMigrationIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobRepository jobRepository;

    @Autowired
    private ResumeJobMatchRepository resumeJobMatchRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Autowired
    private ApplicationTimelineRepository applicationTimelineRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        applicationTimelineRepository.deleteAll();
        applicationRepository.deleteAll();
        resumeJobMatchRepository.deleteAll();
        jobRepository.deleteAll();
        resumeRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Should successfully persist and retrieve full entity relationship graph with JSONB fields")
    @Transactional
    void testFullEntityLifecycle() {
        // 1. Create and persist a User
        User user = User.builder()
                .email("alex.developer@example.com")
                .passwordHash("$2a$12$e8F0l3K1bV0d5rS9uP...")
                .firstName("Alex")
                .lastName("Rivera")
                .role(Role.ROLE_USER)
                .build();
        User savedUser = userRepository.save(user);

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();

        // 2. Create and persist a Resume
        String sampleParsedJson = "{\"summary\":\"Full-Stack Engineer\",\"skills\":[\"Java\",\"Spring Boot\",\"React\"]}";
        Resume resume = Resume.builder()
                .user(savedUser)
                .fileName("Alex_Rivera_Resume.pdf")
                .fileType("application/pdf")
                .fileSize(102400L)
                .storagePath("/uploads/resumes/alex_resume.pdf")
                .rawText("Alex Rivera - Software Engineer with experience in Java, Spring Boot, and React...")
                .parsedData(sampleParsedJson)
                .isPrimary(true)
                .build();
        Resume savedResume = resumeRepository.save(resume);

        assertThat(savedResume.getId()).isNotNull();
        assertThat(savedResume.getUser().getId()).isEqualTo(savedUser.getId());
        assertThat(savedResume.getParsedData()).isEqualTo(sampleParsedJson);
        assertThat(savedResume.getIsPrimary()).isTrue();

        // 3. Create and persist a Job
        String sampleJobSkillsJson = "[\"Java\",\"Spring Boot\",\"PostgreSQL\",\"AWS\"]";
        Job job = Job.builder()
                .user(savedUser)
                .title("Senior Java Developer")
                .company("Acme Corp")
                .location("San Francisco, CA")
                .employmentType(EmploymentType.FULL_TIME)
                .workMode(WorkMode.REMOTE)
                .salaryRange("$130,000 - $160,000")
                .jobUrl("https://acme.example.com/jobs/12345")
                .rawDescription("We are looking for a Senior Java Developer proficient in Spring Boot, PostgreSQL, and AWS.")
                .parsedSkills(sampleJobSkillsJson)
                .build();
        Job savedJob = jobRepository.save(job);

        assertThat(savedJob.getId()).isNotNull();
        assertThat(savedJob.getCompany()).isEqualTo("Acme Corp");
        assertThat(savedJob.getParsedSkills()).isEqualTo(sampleJobSkillsJson);

        // 4. Create and persist a ResumeJobMatch
        ResumeJobMatch match = ResumeJobMatch.builder()
                .resume(savedResume)
                .job(savedJob)
                .matchScore(85)
                .matchedSkills("[\"Java\",\"Spring Boot\"]")
                .missingSkills("[\"AWS\"]")
                .suggestions("[\"Add cloud deployment details to resume\"]")
                .build();
        ResumeJobMatch savedMatch = resumeJobMatchRepository.save(match);

        assertThat(savedMatch.getId()).isNotNull();
        assertThat(savedMatch.getMatchScore()).isEqualTo(85);

        // 5. Create and persist an Application
        Application application = Application.builder()
                .user(savedUser)
                .job(savedJob)
                .resume(savedResume)
                .status(ApplicationStatus.APPLIED)
                .appliedDate(LocalDate.now())
                .salaryOffered("$140,000")
                .notes("Applied via company careers page. Referral from Jane.")
                .build();
        Application savedApplication = applicationRepository.save(application);

        assertThat(savedApplication.getId()).isNotNull();
        assertThat(savedApplication.getStatus()).isEqualTo(ApplicationStatus.APPLIED);

        // 6. Create and persist ApplicationTimeline entry
        ApplicationTimeline timeline = ApplicationTimeline.builder()
                .application(savedApplication)
                .previousStatus(ApplicationStatus.WISHLIST)
                .newStatus(ApplicationStatus.APPLIED)
                .note("Submitted resume and application online")
                .eventDate(OffsetDateTime.now())
                .build();
        ApplicationTimeline savedTimeline = applicationTimelineRepository.save(timeline);

        assertThat(savedTimeline.getId()).isNotNull();
        assertThat(savedTimeline.getNewStatus()).isEqualTo(ApplicationStatus.APPLIED);

        // 7. Create and persist an Interview entry
        Interview interview = Interview.builder()
                .application(savedApplication)
                .roundName("Technical Screening")
                .interviewType(InterviewType.TECHNICAL)
                .scheduledAt(OffsetDateTime.now().plusDays(3))
                .durationMinutes(45)
                .interviewerNames("Sarah Connor")
                .meetingLink("https://meet.google.com/abc-defg-hij")
                .notes("Focus on data structures and Spring Boot architecture")
                .build();
        Interview savedInterview = interviewRepository.save(interview);

        assertThat(savedInterview.getId()).isNotNull();
        assertThat(savedInterview.getRoundName()).isEqualTo("Technical Screening");

        // 8. Verify repository queries
        Optional<User> foundUser = userRepository.findByEmail("alex.developer@example.com");
        assertThat(foundUser).isPresent();

        List<Resume> userResumes = resumeRepository.findByUserIdOrderByCreatedAtDesc(savedUser.getId());
        assertThat(userResumes).hasSize(1);

        List<Application> userApps = applicationRepository.findByUserIdAndStatus(savedUser.getId(), ApplicationStatus.APPLIED);
        assertThat(userApps).hasSize(1);

        List<Interview> appInterviews = interviewRepository.findByApplicationIdOrderByScheduledAtAsc(savedApplication.getId());
        assertThat(appInterviews).hasSize(1);
    }
}
