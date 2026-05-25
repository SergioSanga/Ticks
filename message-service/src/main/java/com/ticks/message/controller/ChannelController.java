package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.command.channel.DeleteChannelCommand;
import com.ticks.message.command.channel.GetChannelCommand;
import com.ticks.message.command.channel.UpdateChannelCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/channels")
public class ChannelController {

    private final CreateChannelCommand createChannelCommand;

    private final UpdateChannelCommand updateChannelCommand;

    private final DeleteChannelCommand deleteChannelCommand;

    private final GetChannelCommand getChannelCommand;

    public ChannelController(CreateChannelCommand createChannelCommand,
                             UpdateChannelCommand updateChannelCommand,
                             DeleteChannelCommand deleteChannelCommand,
                             GetChannelCommand getChannelCommand) {
        this.createChannelCommand = createChannelCommand;
        this.updateChannelCommand = updateChannelCommand;
        this.deleteChannelCommand = deleteChannelCommand;
        this.getChannelCommand = getChannelCommand;
    }

    @GetMapping("/{channelId}")
    public ResponseEntity<ChannelResponseDto> get(
            @RequestHeader("X-Workspace-Id") UUID workspaceId,
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID channelId) {
        getChannelCommand.setInput(workspaceId, channelId);
        getChannelCommand.execute();

        return ResponseEntity.ok(getChannelCommand.getResponse());
    }

    @PostMapping
    public ResponseEntity<ChannelResponseDto> create(
            @RequestHeader("X-Workspace-Id") UUID workspaceId,
            @RequestHeader("X-User-Id") UUID creatorId,
            @Valid @RequestBody ChannelCreateRequestDto request) {
        createChannelCommand.setInput(workspaceId, creatorId, request);
        createChannelCommand.execute();

        ChannelResponseDto response = createChannelCommand.getResponse();
        return ResponseEntity
                .created(URI.create("/channels/" + response.id()))
                .body(response);
    }

    @PutMapping("/{channelId}")
    public ResponseEntity<ChannelResponseDto> update(
            @RequestHeader("X-Workspace-Id") UUID workspaceId,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader("X-Workspace-Role") String workspaceRole,
            @PathVariable UUID channelId,
            @Valid @RequestBody ChannelUpdateRequestDto request) {
        updateChannelCommand.setInput(workspaceId, channelId, userId, workspaceRole, request);
        updateChannelCommand.execute();

        return ResponseEntity.ok(updateChannelCommand.getResponse());
    }

    @DeleteMapping("/{channelId}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Workspace-Id") UUID workspaceId,
            @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "X-Workspace-Role", required = false) String workspaceRole,
            @PathVariable UUID channelId) {
        deleteChannelCommand.setInput(workspaceId, channelId, userId, workspaceRole);
        deleteChannelCommand.execute();

        return ResponseEntity.noContent().build();
    }
}
