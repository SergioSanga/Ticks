package com.ticks.message.gateway.workspaceservice;

import java.util.UUID;

public interface WorkspaceServiceClient {
    String getWorkspaceMemberRole(UUID workspaceId, UUID userId);
    void clearTasksByMessage(UUID messageId);
}
