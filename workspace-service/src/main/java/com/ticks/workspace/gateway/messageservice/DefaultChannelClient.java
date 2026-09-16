package com.ticks.workspace.gateway.messageservice;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "message-service", contextId = "defaultChannelClient",
        configuration = DefaultChannelClientConfig.class)
public interface DefaultChannelClient {
    @PostMapping("/api/internal/workspaces/{workspaceId}/default-channel")
    void ensureDefaultChannel(@PathVariable("workspaceId") UUID workspaceId,
                              @RequestHeader("X-User-Id") UUID ownerId);
}
