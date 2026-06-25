package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.GetMemberRoleInput;
import com.ticks.workspace.command.workspace.GetMemberRoleCommand;
import com.ticks.workspace.constants.ApiRoutes;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_INTERNAL)
@Tag(name = "Internal", description = "Service-to-service communication endpoints")
public class InternalWorkspaceController {

    private final GetMemberRoleCommand getMemberRoleCommand;

    public InternalWorkspaceController(GetMemberRoleCommand getMemberRoleCommand) {
        this.getMemberRoleCommand = getMemberRoleCommand;
    }

    @GetMapping(ApiRoutes.INTERNAL_WORKSPACE_MEMBER_ROLE)
    @Operation(summary = "Get workspace member role",
               description = "Returns the role of a user in a workspace. Used internally by other services via Feign clients.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Role retrieved successfully"),
        @ApiResponse(responseCode = "403", description = "User is not a member of the workspace"),
        @ApiResponse(responseCode = "404", description = "Workspace not found")
    })
    public ResponseEntity<WorkspaceMemberRoleResponseDto> getMemberRole(
            @Parameter(description = "Workspace ID") @PathVariable UUID workspaceId,
            @Parameter(description = "User ID") @PathVariable UUID userId) {
        return ResponseEntity.ok(getMemberRoleCommand.execute(new GetMemberRoleInput(workspaceId, userId)));
    }
}
