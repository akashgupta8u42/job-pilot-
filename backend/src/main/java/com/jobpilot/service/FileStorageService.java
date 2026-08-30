package com.jobpilot.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface FileStorageService {
    String storeFile(MultipartFile file, UUID userId);
    Resource loadFileAsResource(String storagePath);
    void deleteFile(String storagePath);
}
