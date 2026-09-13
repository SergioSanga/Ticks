package com.ticks.message.service;

import com.ticks.message.dto.response.MessageResponseDto;

public record ThreadNotificationContext(MessageResponseDto thread, String conversationName) {
}
