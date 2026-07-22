package com.ticks.message.command.input;

import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.UUID;

public record SearchMessagesInput(UUID conversationId, UUID userId, String query, LocalDate from, LocalDate to, UUID authorId, Pageable pageable) {}
