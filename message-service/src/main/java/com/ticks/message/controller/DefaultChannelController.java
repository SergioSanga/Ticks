package com.ticks.message.controller;

import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.service.DefaultChannelService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DefaultChannelController {
    private final DefaultChannelService channels;

    public DefaultChannelController(DefaultChannelService channels) {
        this.channels = channels;
    }

    @PostMapping("/api/internal/workspaces/{workspaceId}/default-channel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ensureCreated(@PathVariable UUID workspaceId,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID ownerId) {
        channels.ensureCreated(workspaceId, ownerId);
    }
}
