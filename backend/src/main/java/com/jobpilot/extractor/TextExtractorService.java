package com.jobpilot.extractor;

import com.jobpilot.exception.InvalidFileException;
import com.jobpilot.util.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TextExtractorService {

    private final List<TextExtractor> extractors;

    public String extractAndCleanText(InputStream inputStream, String fileType) {
        TextExtractor matchingExtractor = extractors.stream()
                .filter(extractor -> extractor.supports(fileType))
                .findFirst()
                .orElseThrow(() -> new InvalidFileException("No extractor available for file type: " + fileType));

        String rawExtractedText = matchingExtractor.extractText(inputStream);
        return TextUtils.cleanText(rawExtractedText);
    }
}
