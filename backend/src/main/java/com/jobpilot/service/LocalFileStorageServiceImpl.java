package com.jobpilot.service;

import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageServiceImpl.class);

    private final Path rootLocation;

    public LocalFileStorageServiceImpl(@Value("${jobpilot.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
        } catch (IOException e) {
            log.error("Could not initialize storage directory at: {}", rootLocation, e);
            throw new IllegalStateException("Could not initialize storage directory", e);
        }
    }

    @Override
    public String storeFile(MultipartFile file, UUID userId) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Cannot store an empty or null file");
        }

        String originalFilename = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "document"
        );

        if (originalFilename.contains("..")) {
            throw new InvalidFileException("Filename contains invalid relative path sequence: " + originalFilename);
        }

        // Sanitize filename to alphanumeric and standard safe characters
        String sanitizedFilename = originalFilename.replaceAll("[^a-zA-Z0-9._-]", "_");
        String storedFilename = UUID.randomUUID() + "_" + sanitizedFilename;

        try {
            Path userDirectory = rootLocation.resolve(userId.toString()).normalize();
            if (!userDirectory.startsWith(rootLocation)) {
                throw new InvalidFileException("Cannot store file outside the configured upload directory");
            }
            Files.createDirectories(userDirectory);

            Path destinationFile = userDirectory.resolve(storedFilename).normalize();
            if (!destinationFile.startsWith(userDirectory)) {
                throw new InvalidFileException("Cannot store file outside designated user directory");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }

            // Return relative path from root location using forward slashes for cross-platform portability
            String relativePath = userId + "/" + storedFilename;
            log.info("Stored file successfully for user {}: {}", userId, relativePath);
            return relativePath;
        } catch (IOException e) {
            log.error("Failed to store file {}", originalFilename, e);
            throw new InvalidFileException("Failed to store file on filesystem: " + e.getMessage(), e);
        }
    }

    @Override
    public Resource loadFileAsResource(String storagePath) {
        try {
            Path filePath = rootLocation.resolve(storagePath).normalize();
            if (!filePath.startsWith(rootLocation)) {
                throw new SecurityException("Cannot access file outside the upload directory: " + storagePath);
            }

            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("File not found or not readable: " + storagePath);
            }
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Invalid file path format: " + storagePath);
        }
    }

    @Override
    public void deleteFile(String storagePath) {
        if (!StringUtils.hasText(storagePath)) {
            return;
        }
        try {
            Path filePath = rootLocation.resolve(storagePath).normalize();
            if (!filePath.startsWith(rootLocation)) {
                log.warn("Attempted to delete file outside upload directory: {}", storagePath);
                return;
            }
            Files.deleteIfExists(filePath);
            log.info("Deleted file at: {}", storagePath);
        } catch (IOException e) {
            log.warn("Could not delete physical file at {}: {}", storagePath, e.getMessage());
        }
    }
}
