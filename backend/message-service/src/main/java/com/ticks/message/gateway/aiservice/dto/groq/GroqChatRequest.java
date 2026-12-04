package com.ticks.message.gateway.aiservice.dto.groq;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record GroqChatRequest(
    String model,
    List<GroqChatMessage> messages,
    Double temperature,
    @JsonProperty("max_tokens") Integer maxTokens
) {}
