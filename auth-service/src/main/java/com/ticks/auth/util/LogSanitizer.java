package com.ticks.auth.util;

import java.util.regex.Pattern;

public final class LogSanitizer {

    private static final String REDACTED = "[REDACTED]";

    private static final Pattern JWT_PATTERN = Pattern.compile(
            "eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}");

    private static final Pattern SIX_DIGIT_CODE_PATTERN = Pattern.compile("(?<![0-9])[0-9]{6}(?![0-9])");

    private LogSanitizer() {}

    public static String sanitize(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }
        String result = JWT_PATTERN.matcher(input).replaceAll(REDACTED);
        return SIX_DIGIT_CODE_PATTERN.matcher(result).replaceAll(REDACTED);
    }
}
