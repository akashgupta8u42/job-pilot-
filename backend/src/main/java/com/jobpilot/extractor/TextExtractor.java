package com.jobpilot.extractor;

import java.io.InputStream;

public interface TextExtractor {
    boolean supports(String fileType);
    String extractText(InputStream inputStream);
}
