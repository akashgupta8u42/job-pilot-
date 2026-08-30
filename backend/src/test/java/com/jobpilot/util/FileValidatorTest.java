package com.jobpilot.util;

import com.jobpilot.exception.InvalidFileException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileValidatorTest {

    private FileValidator fileValidator;

    @BeforeEach
    void setUp() {
        fileValidator = new FileValidator();
    }

    @Test
    @DisplayName("Should validate valid PDF file with %PDF- header")
    void shouldValidateValidPdf() {
        byte[] pdfContent = "%PDF-1.4 sample content".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", pdfContent);

        String fileType = fileValidator.validateAndGetFileType(file);
        assertThat(fileType).isEqualTo(FileValidator.MIME_TYPE_PDF);
    }

    @Test
    @DisplayName("Should validate valid DOCX file with PK\\x03\\x04 header")
    void shouldValidateValidDocx() {
        byte[] docxContent = new byte[]{0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00};
        MockMultipartFile file = new MockMultipartFile("file", "resume.docx", FileValidator.MIME_TYPE_DOCX, docxContent);

        String fileType = fileValidator.validateAndGetFileType(file);
        assertThat(fileType).isEqualTo("application/docx");
    }

    @Test
    @DisplayName("Should reject PDF file with invalid magic bytes")
    void shouldRejectTamperedPdf() {
        byte[] fakePdf = "This is a plain text file renamed to resume.pdf".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "resume.pdf", "application/pdf", fakePdf);

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("does not match standard PDF header format");
    }

    @Test
    @DisplayName("Should reject DOCX file with invalid magic bytes")
    void shouldRejectTamperedDocx() {
        byte[] fakeDocx = "Plain text pretending to be docx".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "resume.docx", FileValidator.MIME_TYPE_DOCX, fakeDocx);

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("does not match standard DOCX header format");
    }

    @Test
    @DisplayName("Should reject file exceeding 5MB")
    void shouldRejectLargeFile() {
        byte[] largeContent = new byte[(int) FileValidator.MAX_FILE_SIZE_BYTES + 10];
        largeContent[0] = 0x25;
        largeContent[1] = 0x50;
        largeContent[2] = 0x44;
        largeContent[3] = 0x46;
        largeContent[4] = 0x2D;

        MockMultipartFile file = new MockMultipartFile("file", "huge.pdf", "application/pdf", largeContent);

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("exceeds maximum permitted limit of 5MB");
    }

    @Test
    @DisplayName("Should reject unsupported extensions")
    void shouldRejectUnsupportedExtensions() {
        MockMultipartFile file = new MockMultipartFile("file", "script.exe", "application/octet-stream", new byte[]{1, 2, 3, 4});

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(file))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("Unsupported file type");
    }

    @Test
    @DisplayName("Should reject empty or null file")
    void shouldRejectEmptyOrNullFile() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", "resume.pdf", "application/pdf", new byte[0]);

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(emptyFile))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("cannot be null or empty");

        assertThatThrownBy(() -> fileValidator.validateAndGetFileType(null))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("cannot be null or empty");
    }
}
