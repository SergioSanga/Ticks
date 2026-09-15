package com.ticks.message.service;

import com.ticks.message.dto.response.MessageResponseDto;
import java.util.List;
import java.util.UUID;

public record MessagePinResult(MessageResponseDto message, boolean changed, List<UUID> recipientIds) {}
