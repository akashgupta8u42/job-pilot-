package com.jobpilot.service;

import com.jobpilot.dto.resume.ResumeDetailResponse;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.dto.resume.ResumeSummaryResponse;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.extractor.TextExtractorService;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.model.enums.Role;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.util.FileValidator;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.InputStream;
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
class ResumeServiceTest {

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private TextExtractorService textExtractorService;

    @Mock
    private FileValidator fileValidator;

    @Mock
    private com.jobpilot.ai.AiResumeAnalysisService aiResumeAnalysisService;

    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    @Mock
    private org.springframework.data.redis.core.StringRedisTemplate redisTemplate;

    @InjectMocks
    private ResumeServiceImpl resumeService;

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
    @DisplayName("Should upload first resume and mark it as primary")
    void shouldUploadFirstResumeAsPrimary() {
        MockMultipartFile file = new MockMultipartFile("file", "resume1.pdf", "application/pdf", "%PDF-1.4".getBytes());
        UUID resumeId = UUID.randomUUID();
        Resume savedResume = Resume.builder()
                .user(user)
                .fileName("resume1.pdf")
                .fileType("application/pdf")
                .fileSize(file.getSize())
                .storagePath(userId + "/resume1.pdf")
                .rawText("Cleaned extracted text")
                .parsedData("{}")
                .isPrimary(true)
                .build();
        ReflectionTestUtils.setField(savedResume, "id", resumeId);

        when(fileValidator.validateAndGetFileType(file)).thenReturn("application/pdf");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(fileStorageService.storeFile(file, userId)).thenReturn(userId + "/resume1.pdf");
        when(textExtractorService.extractAndCleanText(any(InputStream.class), eq("application/pdf")))
                .thenReturn("Cleaned extracted text");
        when(resumeRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(Collections.emptyList());
        when(resumeRepository.save(any(Resume.class))).thenReturn(savedResume);

        ResumeResponse response = resumeService.uploadResume(file, principal);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(resumeId);
        assertThat(response.fileName()).isEqualTo("resume1.pdf");
        assertThat(response.isPrimary()).isTrue();
        verify(resumeRepository).save(any(Resume.class));
    }

    @Test
    @DisplayName("Should upload second resume and mark it as non-primary")
    void shouldUploadSecondResumeAsNonPrimary() {
        MockMultipartFile file = new MockMultipartFile("file", "resume2.pdf", "application/pdf", "%PDF-1.4".getBytes());
        Resume existingResume = Resume.builder().user(user).isPrimary(true).build();
        UUID resumeId = UUID.randomUUID();
        Resume savedResume = Resume.builder()
                .user(user)
                .fileName("resume2.pdf")
                .fileType("application/pdf")
                .fileSize(file.getSize())
                .storagePath(userId + "/resume2.pdf")
                .rawText("Cleaned text 2")
                .parsedData("{}")
                .isPrimary(false)
                .build();
        ReflectionTestUtils.setField(savedResume, "id", resumeId);

        when(fileValidator.validateAndGetFileType(file)).thenReturn("application/pdf");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(fileStorageService.storeFile(file, userId)).thenReturn(userId + "/resume2.pdf");
        when(textExtractorService.extractAndCleanText(any(InputStream.class), eq("application/pdf")))
                .thenReturn("Cleaned text 2");
        when(resumeRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(existingResume));
        when(resumeRepository.save(any(Resume.class))).thenReturn(savedResume);

        ResumeResponse response = resumeService.uploadResume(file, principal);

        assertThat(response).isNotNull();
        assertThat(response.isPrimary()).isFalse();
    }

    @Test
    @DisplayName("Should retrieve paginated list of user resumes")
    void shouldGetUserResumes() {
        Pageable pageable = PageRequest.of(0, 10);
        Resume resume = Resume.builder()
                .user(user)
                .fileName("resume.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .isPrimary(true)
                .build();
        ReflectionTestUtils.setField(resume, "id", UUID.randomUUID());

        when(resumeRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable))
                .thenReturn(new PageImpl<>(List.of(resume), pageable, 1));

        Page<ResumeSummaryResponse> result = resumeService.getUserResumes(principal, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).fileName()).isEqualTo("resume.pdf");
    }

    @Test
    @DisplayName("Should get resume details by ID")
    void shouldGetResumeById() {
        UUID resumeId = UUID.randomUUID();
        Resume resume = Resume.builder()
                .user(user)
                .fileName("detailed.pdf")
                .fileType("application/pdf")
                .fileSize(2048L)
                .storagePath("path")
                .rawText("Full extracted text")
                .parsedData("{}")
                .isPrimary(true)
                .build();
        ReflectionTestUtils.setField(resume, "id", resumeId);

        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));

        ResumeDetailResponse response = resumeService.getResumeById(resumeId, principal);

        assertThat(response).isNotNull();
        assertThat(response.rawText()).isEqualTo("Full extracted text");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when accessing another user's resume")
    void shouldThrowWhenResumeNotFoundOrNotOwned() {
        UUID otherResumeId = UUID.randomUUID();
        when(resumeRepository.findByIdAndUserId(otherResumeId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeService.getResumeById(otherResumeId, principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Resume not found");
    }

    @Test
    @DisplayName("Should toggle primary resume status")
    void shouldSetPrimaryResume() {
        UUID resumeId = UUID.randomUUID();
        Resume resume = Resume.builder()
                .user(user)
                .fileName("toggle.pdf")
                .isPrimary(false)
                .build();
        ReflectionTestUtils.setField(resume, "id", resumeId);

        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(resumeRepository.save(any(Resume.class))).thenReturn(resume);

        ResumeResponse response = resumeService.setPrimaryResume(resumeId, principal);

        assertThat(response).isNotNull();
        assertThat(resume.getIsPrimary()).isTrue();
        verify(resumeRepository).resetPrimaryByUserId(userId);
        verify(resumeRepository).save(resume);
    }

    @Test
    @DisplayName("Should delete resume and promote next resume if deleted was primary")
    void shouldDeleteResumeAndPromoteNext() {
        UUID resumeId = UUID.randomUUID();
        Resume primaryResume = Resume.builder()
                .user(user)
                .storagePath("path/primary.pdf")
                .isPrimary(true)
                .build();
        ReflectionTestUtils.setField(primaryResume, "id", resumeId);

        UUID remainingId = UUID.randomUUID();
        Resume remainingResume = Resume.builder()
                .user(user)
                .storagePath("path/remaining.pdf")
                .isPrimary(false)
                .build();
        ReflectionTestUtils.setField(remainingResume, "id", remainingId);

        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(primaryResume));
        when(resumeRepository.findByUserIdOrderByCreatedAtDesc(userId)).thenReturn(List.of(remainingResume));

        resumeService.deleteResume(resumeId, principal);

        verify(fileStorageService).deleteFile("path/primary.pdf");
        verify(aiResumeAnalysisService).evictCache(primaryResume.getRawText());
        verify(resumeRepository).delete(primaryResume);
        verify(resumeRepository).save(remainingResume);
        assertThat(remainingResume.getIsPrimary()).isTrue();
    }

    @Test
    @DisplayName("Should reanalyze resume and update parsedData")
    void shouldReanalyzeResumeWithAi() throws Exception {
        UUID resumeId = UUID.randomUUID();
        Resume resume = Resume.builder()
                .user(user)
                .fileName("reanalyze.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("path/reanalyze.pdf")
                .rawText("Old raw text")
                .parsedData("{}")
                .isPrimary(true)
                .build();
        ReflectionTestUtils.setField(resume, "id", resumeId);

        org.springframework.core.io.Resource resource = new org.springframework.core.io.ByteArrayResource("%PDF-1.4".getBytes());
        com.jobpilot.dto.ai.ResumeAnalysisResult analysisResult = new com.jobpilot.dto.ai.ResumeAnalysisResult(
                "Updated summary",
                new com.jobpilot.dto.ai.SkillsDto(List.of("Java"), List.of("Spring Boot"), List.of(), List.of()),
                List.of("Highlight 1"),
                List.of("Strength 1"),
                List.of("Critique 1")
        );

        when(resumeRepository.findByIdAndUserId(resumeId, userId)).thenReturn(Optional.of(resume));
        when(fileStorageService.loadFileAsResource("path/reanalyze.pdf")).thenReturn(resource);
        when(textExtractorService.extractAndCleanText(any(InputStream.class), eq("application/pdf")))
                .thenReturn("Updated extracted text");
        when(aiResumeAnalysisService.analyzeResumeCached("Updated extracted text")).thenReturn(analysisResult);
        when(objectMapper.writeValueAsString(analysisResult)).thenReturn("{\"summary\":\"Updated summary\"}");
        when(resumeRepository.save(any(Resume.class))).thenReturn(resume);

        ResumeDetailResponse response = resumeService.reanalyzeResume(resumeId, principal);

        assertThat(response).isNotNull();
        assertThat(resume.getRawText()).isEqualTo("Updated extracted text");
        verify(aiResumeAnalysisService).analyzeResumeCached("Updated extracted text");
        verify(resumeRepository).save(resume);
    }
}
