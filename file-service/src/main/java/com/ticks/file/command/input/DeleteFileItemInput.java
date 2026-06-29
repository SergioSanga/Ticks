package com.ticks.file.command.input;

import java.util.UUID;

public record DeleteFileItemInput(UUID id, UUID userId) {}
