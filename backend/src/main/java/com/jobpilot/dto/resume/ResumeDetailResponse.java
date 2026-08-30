package com.jobpilot.dto.resume;

import com.jobpilot.model.Resume;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ResumeDetailResponse(
        UUID id,
        UUID userId,
        String fileName,
        String fileType,
        Long fileSize,
        String storagePath,
        String rawText,
        String parsedData,
        Boolean isPrimary,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
    public static ResumeDetailResponse fromEntity(Resume resume) {
        return new ResumeDetailResponse(
                resume.getId(),
                resume.getUser() != null ? resume.getUser().getId() : null,
                resume.getFileName(),
                resume.getFileType(),
                resume.getFileSize(),
                resume.getStoragePath(),
                resume.getRawText(),
                resume.getParsedData(),
                resume.getIsPrimary(),
                resume.getCreatedAt(),
                resume.getUpdatedAt()
        );
    }
}
