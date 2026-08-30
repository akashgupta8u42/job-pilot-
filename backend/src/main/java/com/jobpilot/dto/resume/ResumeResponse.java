package com.jobpilot.dto.resume;

import com.jobpilot.model.Resume;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ResumeResponse(
        UUID id,
        UUID userId,
        String fileName,
        String fileType,
        Long fileSize,
        Boolean isPrimary,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ResumeResponse fromEntity(Resume resume) {
        return new ResumeResponse(
                resume.getId(),
                resume.getUser() != null ? resume.getUser().getId() : null,
                resume.getFileName(),
                resume.getFileType(),
                resume.getFileSize(),
                resume.getIsPrimary(),
                resume.getCreatedAt(),
                resume.getUpdatedAt()
        );
    }
}
