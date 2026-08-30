package com.jobpilot.service;

import com.jobpilot.dto.job.CreateJobRequest;
import com.jobpilot.dto.job.JobResponse;
import com.jobpilot.dto.job.UpdateJobRequest;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface JobService {
    JobResponse createJob(CreateJobRequest request, UserPrincipal currentUser);
    Page<JobResponse> getJobs(UserPrincipal currentUser, String query, WorkMode workMode, EmploymentType employmentType, Pageable pageable);
    JobResponse getJobById(UUID id, UserPrincipal currentUser);
    JobResponse updateJob(UUID id, UpdateJobRequest request, UserPrincipal currentUser);
    void deleteJob(UUID id, UserPrincipal currentUser);
}
