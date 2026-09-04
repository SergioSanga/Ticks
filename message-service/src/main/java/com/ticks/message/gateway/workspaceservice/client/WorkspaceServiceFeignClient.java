package com.ticks.message.gateway.workspaceservice.client;

import com.ticks.message.gateway.workspaceservice.dto.response.WorkspaceMemberRoleResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.UUID;

@FeignClient(name = "workspace-service")
public interface WorkspaceServiceFeignClient {

    @GetMapping("/api/internal/workspaces/{workspaceId}/members/{userId}/role")
    WorkspaceMemberRoleResponseDto getMemberRole(
            @PathVariable("workspaceId") UUID workspaceId,
            @PathVariable("userId") UUID userId);

    @PostMapping("/api/internal/tasks/clear-by-message/{messageId}")
    void clearTasksByMessage(@PathVariable("messageId") UUID messageId);
}
