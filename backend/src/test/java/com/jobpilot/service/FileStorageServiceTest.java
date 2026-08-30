package com.jobpilot.service;

import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private LocalFileStorageServiceImpl storageService;

    @BeforeEach
    void setUp() {
        storageService = new LocalFileStorageServiceImpl(tempDir.toString());
        storageService.init();
    }

    @Test
    @DisplayName("Should store and load file as Resource")
    void shouldStoreAndLoadFile() throws IOException {
        UUID userId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-resume.pdf",
                "application/pdf",
                "PDF Content Stream".getBytes()
        );

        String storagePath = storageService.storeFile(file, userId);
        assertThat(storagePath).startsWith(userId.toString() + "/");
        assertThat(storagePath).contains("test-resume.pdf");

        Resource resource = storageService.loadFileAsResource(storagePath);
        assertThat(resource.exists()).isTrue();
        assertThat(resource.isReadable()).isTrue();
        try (var is = resource.getInputStream()) {
            assertThat(new String(is.readAllBytes())).isEqualTo("PDF Content Stream");
        }
    }

    @Test
    @DisplayName("Should delete stored file")
    void shouldDeleteStoredFile() {
        UUID userId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "delete-me.pdf",
                "application/pdf",
                "Content".getBytes()
        );

        String storagePath = storageService.storeFile(file, userId);
        Resource resource = storageService.loadFileAsResource(storagePath);
        assertThat(resource.exists()).isTrue();

        storageService.deleteFile(storagePath);
        assertThatThrownBy(() -> storageService.loadFileAsResource(storagePath))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should reject filename with relative path traversal sequence")
    void shouldRejectPathTraversal() {
        UUID userId = UUID.randomUUID();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "../../secret.pdf",
                "application/pdf",
                "Secret Content".getBytes()
        );

        assertThatThrownBy(() -> storageService.storeFile(file, userId))
                .isInstanceOf(InvalidFileException.class);
    }
}
