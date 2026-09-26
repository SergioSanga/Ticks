package com.ticks.message.service;

import com.ticks.message.dto.response.AiAnswerResponseDto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AiAnswerService {

    AiAnswerResponseDto answer(UUID workspaceId, UUID userId, String question,
                               List<UUID> messageIds, Map<UUID, String> authors);
}
