package com.jobpilot.extractor;

import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.util.FileValidator;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

@Component
public class PdfTextExtractor implements TextExtractor {

    private static final Logger log = LoggerFactory.getLogger(PdfTextExtractor.class);

    @Override
    public boolean supports(String fileType) {
        return FileValidator.MIME_TYPE_PDF.equalsIgnoreCase(fileType)
                || "pdf".equalsIgnoreCase(fileType)
                || "application/pdf".equalsIgnoreCase(fileType);
    }

    @Override
    public String extractText(InputStream inputStream) {
        try {
            byte[] bytes = inputStream.readAllBytes();
            try (PDDocument document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted()) {
                    throw new InvalidFileException("Cannot extract text from password-protected or encrypted PDF");
                }

                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                return stripper.getText(document);
            }
        } catch (IOException e) {
            log.error("Failed to extract text from PDF", e);
            throw new InvalidFileException("Failed to extract text from PDF document: " + e.getMessage(), e);
        }
    }
}
