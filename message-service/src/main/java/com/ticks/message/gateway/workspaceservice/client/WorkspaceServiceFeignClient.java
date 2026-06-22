package com.ticks.message.gateway.workspaceservice.client;

import com.ticks.message.gateway.workspaceservice.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.message.config.FeignClientConfiguration;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "workspace-service", configuration = FeignClientConfiguration.class)
public interface WorkspaceServiceFeignClient {

    @GetMapping("/api/internal/workspaces/{workspaceId}/members/{userId}/role")
    WorkspaceMemberRoleResponseDto getMemberRole(
            @PathVariable("workspaceId") UUID workspaceId,
            @PathVariable("userId") UUID userId);
}
