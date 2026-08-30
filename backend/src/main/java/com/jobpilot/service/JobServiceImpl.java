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
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.repository.JobRepository;
import com.jobpilot.repository.UserRepository;
import com.jobpilot.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobServiceImpl implements JobService {

    private static final Logger log = LoggerFactory.getLogger(JobServiceImpl.class);

    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final AiJobAnalysisService aiJobAnalysisService;
    private final ObjectMapper objectMapper;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional
    public JobResponse createJob(CreateJobRequest request, UserPrincipal currentUser) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + currentUser.getId()));

        JobRequirementsResult reqResult = aiJobAnalysisService.extractJobRequirementsCached(request.rawDescription());
        String parsedSkillsJson = serializeSkills(reqResult);

        Job job = Job.builder()
                .user(user)
                .title(request.title().trim())
                .company(request.company().trim())
                .location(request.location() != null ? request.location().trim() : null)
                .employmentType(request.employmentType() != null ? request.employmentType() : EmploymentType.FULL_TIME)
                .workMode(request.workMode() != null ? request.workMode() : WorkMode.REMOTE)
                .salaryRange(request.salaryRange() != null ? request.salaryRange().trim() : null)
                .jobUrl(request.jobUrl() != null ? request.jobUrl().trim() : null)
                .rawDescription(request.rawDescription().trim())
                .parsedSkills(parsedSkillsJson)
                .build();

        Job savedJob = jobRepository.save(job);
        log.info("Created job posting with id: {} for user: {}", savedJob.getId(), user.getId());

        return JobResponse.fromEntity(savedJob);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobResponse> getJobs(
            UserPrincipal currentUser,
            String query,
            WorkMode workMode,
            EmploymentType employmentType,
            Pageable pageable
    ) {
        String searchQuery = StringUtils.hasText(query) ? query.trim() : null;
        Page<Job> jobs = jobRepository.searchJobs(currentUser.getId(), searchQuery, workMode, employmentType, pageable);
        return jobs.map(JobResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public JobResponse getJobById(UUID id, UserPrincipal currentUser) {
        Job job = jobRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + id));

        return JobResponse.fromEntity(job);
    }

    @Override
    @Transactional
    public JobResponse updateJob(UUID id, UpdateJobRequest request, UserPrincipal currentUser) {
        Job job = jobRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + id));

        boolean descriptionChanged = !job.getRawDescription().equals(request.rawDescription().trim());
        if (descriptionChanged) {
            aiJobAnalysisService.evictCache(job.getRawDescription());
            JobRequirementsResult reqResult = aiJobAnalysisService.extractJobRequirementsCached(request.rawDescription().trim());
            job.setParsedSkills(serializeSkills(reqResult));
            evictJobMatchCaches(job.getId());
        }

        job.setTitle(request.title().trim());
        job.setCompany(request.company().trim());
        job.setLocation(request.location() != null ? request.location().trim() : null);
        job.setEmploymentType(request.employmentType() != null ? request.employmentType() : EmploymentType.FULL_TIME);
        job.setWorkMode(request.workMode() != null ? request.workMode() : WorkMode.REMOTE);
        job.setSalaryRange(request.salaryRange() != null ? request.salaryRange().trim() : null);
        job.setJobUrl(request.jobUrl() != null ? request.jobUrl().trim() : null);
        job.setRawDescription(request.rawDescription().trim());

        Job updatedJob = jobRepository.save(job);
        log.info("Updated job posting with id: {} for user: {}", id, currentUser.getId());

        return JobResponse.fromEntity(updatedJob);
    }

    @Override
    @Transactional
    public void deleteJob(UUID id, UserPrincipal currentUser) {
        Job job = jobRepository.findByIdAndUserId(id, currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found with id: " + id));

        aiJobAnalysisService.evictCache(job.getRawDescription());
        evictJobMatchCaches(id);

        jobRepository.delete(job);
        log.info("Deleted job posting with id: {} for user: {}", id, currentUser.getId());
    }

    private String serializeSkills(JobRequirementsResult reqResult) {
        Set<String> allSkills = new LinkedHashSet<>();
        if (reqResult.requiredSkills() != null) {
            allSkills.addAll(reqResult.requiredSkills());
        }
        if (reqResult.niceToHaveSkills() != null) {
            allSkills.addAll(reqResult.niceToHaveSkills());
        }

        try {
            return objectMapper.writeValueAsString(new ArrayList<>(allSkills));
        } catch (Exception e) {
            log.warn("Failed to serialize job parsed skills: {}", e.getMessage());
            return "[]";
        }
    }

    private void evictJobMatchCaches(UUID jobId) {
        try {
            Set<String> keys = redisTemplate.keys("match:r:*:j:" + jobId);
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
                log.info("Evicted {} match cache keys for job id: {}", keys.size(), jobId);
            }
        } catch (Exception e) {
            log.warn("Failed to evict match cache keys for job {}: {}", jobId, e.getMessage());
        }
    }
}
