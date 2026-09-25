package com.ticks.message.dto.request;

import java.time.LocalDate;
import java.util.UUID;

public record AiSearchRequestDto(
    String query,
    UUID channel,
    LocalDate from,
    LocalDate to,
    String author,
    Integer topK
) {}
