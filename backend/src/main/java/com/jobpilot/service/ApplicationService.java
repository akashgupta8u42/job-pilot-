package com.jobpilot.service;

import com.jobpilot.dto.application.ApplicationDetailResponse;
import com.jobpilot.dto.application.ApplicationResponse;
import com.jobpilot.dto.application.CreateApplicationRequest;
import com.jobpilot.dto.application.UpdateApplicationRequest;
import com.jobpilot.dto.application.UpdateStatusRequest;
import com.jobpilot.model.enums.ApplicationStatus;
import com.jobpilot.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ApplicationService {

    ApplicationResponse createApplication(CreateApplicationRequest request, UserPrincipal currentUser);

    Page<ApplicationResponse> getApplications(UserPrincipal currentUser, ApplicationStatus status, Pageable pageable);

    ApplicationDetailResponse getApplicationById(UUID id, UserPrincipal currentUser);

    ApplicationResponse updateStatus(UUID id, UpdateStatusRequest request, UserPrincipal currentUser);

    ApplicationResponse updateApplication(UUID id, UpdateApplicationRequest request, UserPrincipal currentUser);

    void deleteApplication(UUID id, UserPrincipal currentUser);
}
