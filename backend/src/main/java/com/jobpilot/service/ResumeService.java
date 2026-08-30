package com.jobpilot.service;

import com.jobpilot.dto.resume.ResumeDetailResponse;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.dto.resume.ResumeSummaryResponse;
import com.jobpilot.security.UserPrincipal;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface ResumeService {
    ResumeResponse uploadResume(MultipartFile file, UserPrincipal currentUser);
    Page<ResumeSummaryResponse> getUserResumes(UserPrincipal currentUser, Pageable pageable);
    ResumeDetailResponse getResumeById(UUID resumeId, UserPrincipal currentUser);
    Resource downloadResumeFile(UUID resumeId, UserPrincipal currentUser);
    ResumeResponse setPrimaryResume(UUID resumeId, UserPrincipal currentUser);
    void deleteResume(UUID resumeId, UserPrincipal currentUser);
    ResumeDetailResponse reanalyzeResume(UUID resumeId, UserPrincipal currentUser);
}
