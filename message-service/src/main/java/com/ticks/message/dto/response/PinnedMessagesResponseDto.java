package com.ticks.message.dto.response;

import java.util.List;

public record PinnedMessagesResponseDto(
    List<MessageResponseDto> messages,
    long totalCount,
    boolean hasMore,
    boolean canManage
) {}
