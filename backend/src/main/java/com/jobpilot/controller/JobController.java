package com.jobpilot.controller;

import com.jobpilot.dto.job.CreateJobRequest;
import com.jobpilot.dto.job.JobResponse;
import com.jobpilot.dto.job.UpdateJobRequest;
import com.jobpilot.model.enums.EmploymentType;
import com.jobpilot.model.enums.WorkMode;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Tag(name = "Jobs", description = "Endpoints for target job postings management, search, and skill extraction")
@SecurityRequirement(name = "Bearer Authentication")
public class JobController {

    private final JobService jobService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a target job posting", description = "Creates a job posting, parses required skills via AI, and stores the metadata.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Job created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<JobResponse> createJob(
            @Valid @RequestBody CreateJobRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        JobResponse response = jobService.createJob(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Search and list user jobs", description = "Returns a paginated list of jobs owned by the authenticated user, with optional keyword and filter criteria.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Jobs retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Page<JobResponse>> getJobs(
            @Parameter(description = "Search query matching title or company")
            @RequestParam(name = "query", required = false) String query,
            @Parameter(description = "Filter by work mode (REMOTE, HYBRID, ONSITE)")
            @RequestParam(name = "workMode", required = false) WorkMode workMode,
            @Parameter(description = "Filter by employment type (FULL_TIME, PART_TIME, CONTRACT, INTERNSHIP)")
            @RequestParam(name = "employmentType", required = false) EmploymentType employmentType,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        Page<JobResponse> response = jobService.getJobs(currentUser, query, workMode, employmentType, pageable);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job by ID", description = "Retrieves full job posting details for the authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Job details retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Job not found or belongs to another user")
    })
    public ResponseEntity<JobResponse> getJobById(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        JobResponse response = jobService.getJobById(id, currentUser);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update job posting", description = "Updates job posting metadata and re-extracts skills if description was modified.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Job updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Job not found")
    })
    public ResponseEntity<JobResponse> updateJob(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateJobRequest request,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        JobResponse response = jobService.updateJob(id, request, currentUser);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete job posting", description = "Deletes job posting and cascades deletion to associated match records.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Job deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Job not found")
    })
    public ResponseEntity<Void> deleteJob(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        jobService.deleteJob(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
