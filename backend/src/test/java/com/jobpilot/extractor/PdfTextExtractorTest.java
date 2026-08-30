package com.jobpilot.extractor;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class PdfTextExtractorTest {

    private PdfTextExtractor pdfTextExtractor;

    @BeforeEach
    void setUp() {
        pdfTextExtractor = new PdfTextExtractor();
    }

    @Test
    @DisplayName("Should extract text from standard PDF")
    void shouldExtractTextFromPdf() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText("Alex Rivera - Senior Java Developer");
                stream.endText();
            }
            doc.save(baos);
        }

        String extracted = pdfTextExtractor.extractText(new ByteArrayInputStream(baos.toByteArray()));
        assertThat(extracted).contains("Alex Rivera - Senior Java Developer");
    }

    @Test
    @DisplayName("Should verify supported MIME types")
    void shouldSupportPdfTypes() {
        assertThat(pdfTextExtractor.supports("application/pdf")).isTrue();
        assertThat(pdfTextExtractor.supports("pdf")).isTrue();
        assertThat(pdfTextExtractor.supports("application/docx")).isFalse();
    }
}
