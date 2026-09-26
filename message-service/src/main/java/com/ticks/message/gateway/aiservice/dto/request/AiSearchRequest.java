package com.ticks.message.gateway.aiservice.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AiSearchRequest(
    String query,
    @JsonProperty("top_k") Integer topK,
    @JsonProperty("workspace_id") String workspaceId,
    @JsonProperty("user_id") String userId,
    @JsonProperty("conversation_id") String conversationId,
    @JsonProperty("author_id") String authorId,
    @JsonProperty("from_date") String fromDate,
    @JsonProperty("to_date") String toDate
) {}
