package com.ticks.message.gateway.aiservice.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AiSearchResult(
    @JsonProperty("id") String id,
    @JsonProperty("text") String text,
    @JsonProperty("author") String author,
    @JsonProperty("score") Double score
) {}
