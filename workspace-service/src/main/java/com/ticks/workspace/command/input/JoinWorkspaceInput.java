package com.ticks.workspace.command.input;

import java.util.UUID;

public record JoinWorkspaceInput(String code, UUID userId) {}
