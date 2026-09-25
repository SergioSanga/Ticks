package com.ticks.message.gateway.aiservice.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record AiSummarizeRequest(
    List<String> messages,
    @JsonProperty("user_id") String userId,
    @JsonProperty("workspace_id") String workspaceId,
    @JsonProperty("conversation_id") String conversationId
) {}
