package com.jobpilot.util;

import java.util.regex.Pattern;

public final class TextUtils {

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");
    private static final Pattern EXCESSIVE_NEWLINES = Pattern.compile("\\n{3,}");
    private static final Pattern TRAILING_SPACES_PER_LINE = Pattern.compile("[ \\t]+$", Pattern.MULTILINE);

    private TextUtils() {
        // Utility class
    }

    public static String cleanText(String rawText) {
        if (rawText == null) {
            return "";
        }

        // 1. Remove non-printable control characters except \r, \n, \t
        String cleaned = CONTROL_CHARS.matcher(rawText).replaceAll("");

        // 2. Standardize line endings (\r\n -> \n, \r -> \n)
        cleaned = cleaned.replace("\r\n", "\n").replace('\r', '\n');

        // 3. Remove trailing whitespace on each line
        cleaned = TRAILING_SPACES_PER_LINE.matcher(cleaned).replaceAll("");

        // 4. Replace 3 or more consecutive newlines with 2 newlines
        cleaned = EXCESSIVE_NEWLINES.matcher(cleaned).replaceAll("\n\n");

        // 5. Trim leading and trailing document whitespace
        return cleaned.trim();
    }
}
