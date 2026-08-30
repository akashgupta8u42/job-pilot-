package com.jobpilot.dto.resume;

import com.jobpilot.model.Resume;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ResumeSummaryResponse(
        UUID id,
        String fileName,
        String fileType,
        Long fileSize,
        Boolean isPrimary,
        OffsetDateTime createdAt
) {
    public static ResumeSummaryResponse fromEntity(Resume resume) {
        return new ResumeSummaryResponse(
                resume.getId(),
                resume.getFileName(),
                resume.getFileType(),
                resume.getFileSize(),
                resume.getIsPrimary(),
                resume.getCreatedAt()
        );
    }
}
