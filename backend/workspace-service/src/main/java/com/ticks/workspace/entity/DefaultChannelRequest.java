package com.ticks.workspace.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "default_channel_requests")
public class DefaultChannelRequest {
    @Id
    private UUID workspaceId;
    private UUID ownerId;

    protected DefaultChannelRequest() {}

    public DefaultChannelRequest(UUID workspaceId, UUID ownerId) {
        this.workspaceId = workspaceId;
        this.ownerId = ownerId;
    }

    public UUID getWorkspaceId() { return workspaceId; }
    public UUID getOwnerId() { return ownerId; }
}
