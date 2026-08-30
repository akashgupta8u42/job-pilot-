package com.jobpilot.extractor;

import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.util.FileValidator;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;

@Component
public class DocxTextExtractor implements TextExtractor {

    private static final Logger log = LoggerFactory.getLogger(DocxTextExtractor.class);

    @Override
    public boolean supports(String fileType) {
        return "application/docx".equalsIgnoreCase(fileType)
                || FileValidator.MIME_TYPE_DOCX.equalsIgnoreCase(fileType)
                || "docx".equalsIgnoreCase(fileType)
                || "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equalsIgnoreCase(fileType);
    }

    @Override
    public String extractText(InputStream inputStream) {
        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder sb = new StringBuilder();

            for (IBodyElement element : document.getBodyElements()) {
                if (element instanceof XWPFParagraph paragraph) {
                    String text = paragraph.getText();
                    if (StringUtils.hasText(text)) {
                        sb.append(text).append("\n");
                    }
                } else if (element instanceof XWPFTable table) {
                    for (XWPFTableRow row : table.getRows()) {
                        StringBuilder rowBuilder = new StringBuilder();
                        for (XWPFTableCell cell : row.getTableCells()) {
                            String text = cell.getText();
                            if (StringUtils.hasText(text)) {
                                if (!rowBuilder.isEmpty()) {
                                    rowBuilder.append(" | ");
                                }
                                rowBuilder.append(text.trim());
                            }
                        }
                        if (!rowBuilder.isEmpty()) {
                            sb.append(rowBuilder).append("\n");
                        }
                    }
                }
            }

            return sb.toString();
        } catch (IOException e) {
            log.error("Failed to extract text from DOCX", e);
            throw new InvalidFileException("Failed to extract text from DOCX document: " + e.getMessage(), e);
        }
    }
}
