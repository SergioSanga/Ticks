package com.ticks.message.service.preview;

import java.util.List;
import java.util.regex.Pattern;

public final class MessageUrls {
    private static final Pattern URL = Pattern.compile("https?://[^\\s<>\"'`]+", Pattern.CASE_INSENSITIVE);

    private MessageUrls() {}

    public static List<String> extract(String content) {
        if (content == null) return List.of();
        return URL.matcher(content).results()
                .map(match -> trimPunctuation(match.group()))
                .distinct().limit(3).toList();
    }

    private static String trimPunctuation(String url) {
        String trimmed = url.replaceAll("[.,!?:;*]+$", "");
        while (trimmed.endsWith(")") && trimmed.chars().filter(c -> c == ')').count()
                > trimmed.chars().filter(c -> c == '(').count()) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
