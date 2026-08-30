package com.jobpilot.service;

import com.jobpilot.dto.resume.ResumeDetailResponse;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.dto.resume.ResumeSummaryResponse;
import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.exception.ResourceNotFoundException;
import com.jobpilot.extractor.TextExtractorService;
import com.jobpilot.model.Resume;
import com.jobpilot.model.User;
import com.jobpilot.repository.ResumeRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.util.FileValidator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResumeServiceImpl implements ResumeService {

    private static final Logger log = LoggerFactory.getLogger(ResumeServiceImpl.class);

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final TextExtractorService textExtractorService;
    private final FileValidator fileValidator;
    private final com.jobpilot.ai.AiResumeAnalysisService aiResumeAnalysisService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    private final org.springframework.data.redis.core.StringRedisTemplate redisTemplate;

    @Override
    @Transactional
    public ResumeResponse uploadResume(MultipartFile file, UserPrincipal currentUser) {
        String fileType = fileValidator.validateAndGetFileType(file);

        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        String storagePath = fileStorageService.storeFile(file, user.getId());

        String rawText;
        try (InputStream inputStream = file.getInputStream()) {
            rawText = textExtractorService.extractAndCleanText(inputStream, fileType);
        } catch (IOException e) {
            fileStorageService.deleteFile(storagePath);
            log.error("Failed to read uploaded resume file for user: {}", user.getId(), e);
            throw new InvalidFileException("Failed to process uploaded file: " + e.getMessage(), e);
        }

        // Execute AI analysis (cached via Redis)
        com.jobpilot.dto.ai.ResumeAnalysisResult analysisResult = aiResumeAnalysisService.analyzeResumeCached(rawText);
        String parsedDataJson;
        try {
            parsedDataJson = objectMapper.writeValueAsString(analysisResult);
        } catch (Exception e) {
            log.warn("Failed to serialize AI analysis result to JSON string: {}", e.getMessage());
            parsedDataJson = "{}";
        }

        boolean hasExistingResumes = !resumeRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).isEmpty();
        boolean isPrimary = !hasExistingResumes;

        Resume resume = Resume.builder()
                .user(user)
                .fileName(file.getOriginalFilename())
                .fileType(fileType)
                .fileSize(file.getSize())
                .storagePath(storagePath)
                .rawText(rawText)
                .parsedData(parsedDataJson)
                .isPrimary(isPrimary)
                .build();

        Resume savedResume = resumeRepository.save(resume);
        log.info("Uploaded, extracted, and AI-analyzed resume with id: {} for user: {}", savedResume.getId(), user.getId());

        return ResumeResponse.fromEntity(savedResume);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResumeSummaryResponse> getUserResumes(UserPrincipal currentUser, Pageable pageable) {
        Page<Resume> resumes = resumeRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId(), pageable);
        return resumes.map(ResumeSummaryResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeDetailResponse getResumeById(UUID resumeId, UserPrincipal currentUser) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        return ResumeDetailResponse.fromEntity(resume);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadResumeFile(UUID resumeId, UserPrincipal currentUser) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        return fileStorageService.loadFileAsResource(resume.getStoragePath());
    }

    @Override
    @Transactional
    public ResumeResponse setPrimaryResume(UUID resumeId, UserPrincipal currentUser) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        resumeRepository.resetPrimaryByUserId(currentUser.getId());
        resume.setIsPrimary(true);
        Resume updatedResume = resumeRepository.save(resume);

        log.info("Set resume {} as primary for user {}", resumeId, currentUser.getId());
        return ResumeResponse.fromEntity(updatedResume);
    }

    @Override
    @Transactional
    public void deleteResume(UUID resumeId, UserPrincipal currentUser) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        boolean wasPrimary = Boolean.TRUE.equals(resume.getIsPrimary());
        aiResumeAnalysisService.evictCache(resume.getRawText());
        evictResumeMatchCaches(resumeId);
        fileStorageService.deleteFile(resume.getStoragePath());
        resumeRepository.delete(resume);
        log.info("Deleted resume {} for user {}", resumeId, currentUser.getId());

        if (wasPrimary) {
            List<Resume> remaining = resumeRepository.findByUserIdOrderByCreatedAtDesc(currentUser.getId());
            if (!remaining.isEmpty()) {
                Resume nextPrimary = remaining.get(0);
                nextPrimary.setIsPrimary(true);
                resumeRepository.save(nextPrimary);
                log.info("Promoted resume {} to primary for user {}", nextPrimary.getId(), currentUser.getId());
            }
        }
    }

    @Override
    @Transactional
    public ResumeDetailResponse reanalyzeResume(UUID resumeId, UserPrincipal currentUser) {
        Resume resume = resumeRepository.findByIdAndUserId(resumeId, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + resumeId));

        Resource resource = fileStorageService.loadFileAsResource(resume.getStoragePath());
        try (InputStream inputStream = resource.getInputStream()) {
            String updatedText = textExtractorService.extractAndCleanText(inputStream, resume.getFileType());
            resume.setRawText(updatedText);

            com.jobpilot.dto.ai.ResumeAnalysisResult analysisResult = aiResumeAnalysisService.analyzeResumeCached(updatedText);
            String parsedDataJson;
            try {
                parsedDataJson = objectMapper.writeValueAsString(analysisResult);
            } catch (Exception e) {
                log.warn("Failed to serialize AI analysis result on reanalyze: {}", e.getMessage());
                parsedDataJson = "{}";
            }
            resume.setParsedData(parsedDataJson);
            evictResumeMatchCaches(resumeId);
        } catch (IOException e) {
            log.error("Failed to reanalyze resume file for id: {}", resumeId, e);
            throw new InvalidFileException("Failed to read stored resume file: " + e.getMessage(), e);
        }

        Resume savedResume = resumeRepository.save(resume);
        log.info("Reanalyzed resume {} with updated AI analysis", resumeId);
        return ResumeDetailResponse.fromEntity(savedResume);
    }

    private void evictResumeMatchCaches(UUID resumeId) {
        try {
            java.util.Set<String> keys = redisTemplate.keys("match:r:" + resumeId + ":j:*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Evicted {} match cache keys for resume id: {}", keys.size(), resumeId);
            }
        } catch (Exception e) {
            log.warn("Failed to evict match cache keys for resume {}: {}", resumeId, e.getMessage());
        }
    }
}
