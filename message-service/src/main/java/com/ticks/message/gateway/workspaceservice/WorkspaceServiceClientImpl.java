package com.ticks.message.gateway.workspaceservice;

import com.ticks.message.gateway.workspaceservice.client.WorkspaceServiceFeignClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class WorkspaceServiceClientImpl implements WorkspaceServiceClient {

    private final WorkspaceServiceFeignClient feignClient;

    public WorkspaceServiceClientImpl(WorkspaceServiceFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    @Override
    public String getWorkspaceMemberRole(UUID workspaceId, UUID userId) {
        log.debug("Fetching workspace member role for user {} in workspace {}", userId, workspaceId);
        return feignClient.getMemberRole(workspaceId, userId).role();
    }

    @Override
    public List<UUID> getWorkspaceMemberIds(UUID workspaceId) {
        log.debug("Fetching workspace member IDs for workspace {}", workspaceId);
        return feignClient.getMemberIds(workspaceId);
    }

    @Override
    public void clearTasksByMessage(UUID messageId) {
        try {
            feignClient.clearTasksByMessage(messageId);
        } catch (Exception e) {
            log.warn("Failed to clear tasks for message {}", messageId, e);
        }
    }
}
