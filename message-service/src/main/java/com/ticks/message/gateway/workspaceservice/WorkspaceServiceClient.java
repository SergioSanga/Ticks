package com.ticks.message.gateway.workspaceservice;

import java.util.List;
import java.util.UUID;

public interface WorkspaceServiceClient {
    String getWorkspaceMemberRole(UUID workspaceId, UUID userId);
    List<UUID> getWorkspaceMemberIds(UUID workspaceId);
    void clearTasksByMessage(UUID messageId);
}
