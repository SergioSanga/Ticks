package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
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

    public ChannelController(CreateChannelCommand createChannelCommand) {
        this.createChannelCommand = createChannelCommand;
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
}
