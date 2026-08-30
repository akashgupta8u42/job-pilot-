package com.jobpilot.controller;

import com.jobpilot.dto.resume.ResumeDetailResponse;
import com.jobpilot.dto.resume.ResumeResponse;
import com.jobpilot.dto.resume.ResumeSummaryResponse;
import com.jobpilot.security.UserPrincipal;
import com.jobpilot.service.ResumeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
@RequiredArgsConstructor
@Tag(name = "Resumes", description = "Endpoints for resume upload, text extraction, listing, download, and management")
@SecurityRequirement(name = "Bearer Authentication")
public class ResumeController {

    private final ResumeService resumeService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload and extract a resume file", description = "Accepts .pdf or .docx resumes up to 5MB, performs magic byte validation, extracts text, and stores the file.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Resume uploaded and extracted successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid file type, size exceeded, or corrupted file"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ResumeResponse> uploadResume(
            @Parameter(description = "Resume file (.pdf or .docx, max 5MB)")
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        ResumeResponse response = resumeService.uploadResume(file, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "List user resumes", description = "Returns a paginated list of resumes owned by the authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resumes retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<Page<ResumeSummaryResponse>> getUserResumes(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<ResumeSummaryResponse> resumes = resumeService.getUserResumes(currentUser, pageable);
        return ResponseEntity.ok(resumes);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get resume details by ID", description = "Retrieves full resume details including extracted raw text and parsed data.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resume details retrieved successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume not found or belongs to another user")
    })
    public ResponseEntity<ResumeDetailResponse> getResumeById(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        ResumeDetailResponse response = resumeService.getResumeById(id, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download original resume file", description = "Streams the original uploaded PDF or DOCX file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "File downloaded successfully", content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE)),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume or file not found")
    })
    public ResponseEntity<Resource> downloadResumeFile(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) throws IOException {
        ResumeDetailResponse resume = resumeService.getResumeById(id, currentUser);
        Resource resource = resumeService.downloadResumeFile(id, currentUser);

        String contentType = resume.fileType();
        if (contentType == null || contentType.isBlank()) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resume.fileName() + "\"")
                .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(resource.contentLength()))
                .body(resource);
    }

    @PatchMapping("/{id}/primary")
    @Operation(summary = "Set resume as primary", description = "Marks the specified resume as the user's primary resume, unsetting previous primary resumes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Primary resume set successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume not found")
    })
    public ResponseEntity<ResumeResponse> setPrimaryResume(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        ResumeResponse response = resumeService.setPrimaryResume(id, currentUser);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete resume", description = "Deletes the resume database record and removes the physical file from disk.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Resume deleted successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume not found")
    })
    public ResponseEntity<Void> deleteResume(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        resumeService.deleteResume(id, currentUser);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reanalyze")
    @Operation(summary = "Re-extract / re-analyze resume", description = "Re-runs text extraction on an existing stored resume.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resume re-analyzed successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized"),
            @ApiResponse(responseCode = "404", description = "Resume not found")
    })
    public ResponseEntity<ResumeDetailResponse> reanalyzeResume(
            @PathVariable("id") UUID id,
            @AuthenticationPrincipal UserPrincipal currentUser
    ) {
        ResumeDetailResponse response = resumeService.reanalyzeResume(id, currentUser);
        return ResponseEntity.ok(response);
    }
}
