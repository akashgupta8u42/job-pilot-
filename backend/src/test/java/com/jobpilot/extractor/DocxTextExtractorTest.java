package com.jobpilot.extractor;

import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class DocxTextExtractorTest {

    private DocxTextExtractor docxTextExtractor;

    @BeforeEach
    void setUp() {
        docxTextExtractor = new DocxTextExtractor();
    }

    @Test
    @DisplayName("Should extract text from standard DOCX")
    void shouldExtractTextFromDocx() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (XWPFDocument doc = new XWPFDocument()) {
            XWPFParagraph paragraph = doc.createParagraph();
            XWPFRun run = paragraph.createRun();
            run.setText("Jane Doe - Full Stack Engineer");
            doc.write(baos);
        }

        String extracted = docxTextExtractor.extractText(new ByteArrayInputStream(baos.toByteArray()));
        assertThat(extracted).contains("Jane Doe - Full Stack Engineer");
    }

    @Test
    @DisplayName("Should verify supported MIME types")
    void shouldSupportDocxTypes() {
        assertThat(docxTextExtractor.supports("application/vnd.openxmlformats-officedocument.wordprocessingml.document")).isTrue();
        assertThat(docxTextExtractor.supports("docx")).isTrue();
        assertThat(docxTextExtractor.supports("application/pdf")).isFalse();
    }
}
