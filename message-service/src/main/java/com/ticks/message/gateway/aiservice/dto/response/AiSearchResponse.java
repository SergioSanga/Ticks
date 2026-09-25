package com.ticks.message.gateway.aiservice.dto.response;

import java.util.List;

public record AiSearchResponse(
    String query,
    List<AiSearchResult> results,
    String message
) {}
