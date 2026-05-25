package com.ticks.message.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponseDto(
        int status,
        String message,
        LocalDateTime timestamp,
        Map<String, String> errors
) {

    public ErrorResponseDto(int status, String message, LocalDateTime timestamp) {
        this(status, message, timestamp, null);
    }
}