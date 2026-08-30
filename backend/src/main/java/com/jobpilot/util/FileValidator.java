package com.jobpilot.util;

import com.jobpilot.exception.InvalidFileException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Set;

@Component
public class FileValidator {

    public static final long MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024; // 5MB

    public static final String MIME_TYPE_PDF = "application/pdf";
    public static final String MIME_TYPE_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private static final byte[] PDF_MAGIC_BYTES = new byte[]{0x25, 0x50, 0x44, 0x46, 0x2D}; // %PDF-
    private static final byte[] DOCX_MAGIC_BYTES = new byte[]{0x50, 0x4B, 0x03, 0x04}; // PK\x03\x04 (ZIP format)

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "docx");

    public String validateAndGetFileType(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Upload file cannot be null or empty");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new InvalidFileException("File size exceeds maximum permitted limit of 5MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (!StringUtils.hasText(originalFilename)) {
            throw new InvalidFileException("File name cannot be empty");
        }

        String extension = getFileExtension(originalFilename);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidFileException("Unsupported file type ." + extension + ". Only .pdf and .docx files are supported");
        }

        byte[] headerBytes = extractHeaderBytes(file, 8);

        if ("pdf".equals(extension)) {
            if (!isPdf(headerBytes)) {
                throw new InvalidFileException("File content does not match standard PDF header format");
            }
            return MIME_TYPE_PDF;
        } else {
            if (!isDocx(headerBytes)) {
                throw new InvalidFileException("File content does not match standard DOCX header format");
            }
            return "application/docx";
        }
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == filename.length() - 1) {
            return "";
        }
        return filename.substring(lastDotIndex + 1).toLowerCase();
    }

    private byte[] extractHeaderBytes(MultipartFile file, int byteCount) {
        try (InputStream is = file.getInputStream()) {
            byte[] bytes = new byte[byteCount];
            int read = is.read(bytes);
            if (read < Math.min(byteCount, 4)) {
                throw new InvalidFileException("File is corrupted or too short");
            }
            return bytes;
        } catch (IOException e) {
            throw new InvalidFileException("Failed to read file header: " + e.getMessage(), e);
        }
    }

    private boolean isPdf(byte[] header) {
        if (header.length < PDF_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC_BYTES.length; i++) {
            if (header[i] != PDF_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean isDocx(byte[] header) {
        if (header.length < DOCX_MAGIC_BYTES.length) {
            return false;
        }
        for (int i = 0; i < DOCX_MAGIC_BYTES.length; i++) {
            if (header[i] != DOCX_MAGIC_BYTES[i]) {
                return false;
            }
        }
        return true;
    }
}
