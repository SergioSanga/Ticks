package com.ticks.message.controller;

import com.ticks.message.command.input.GetPinnedMessagesInput;
import com.ticks.message.command.input.SetMessagePinnedInput;
import com.ticks.message.command.message.GetPinnedMessagesCommand;
import com.ticks.message.command.message.SetMessagePinnedCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.PinnedMessagesResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@RequiredArgsConstructor
@Tag(name = "Pinned messages")
public class MessagePinController {
    private final SetMessagePinnedCommand setMessagePinnedCommand;
    private final GetPinnedMessagesCommand getPinnedMessagesCommand;

    @PostMapping(ApiRoutes.MESSAGE_PIN)
    @Operation(summary = "Pin a channel message")
    public MessageResponseDto pin(@PathVariable UUID messageId,
        @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return setMessagePinnedCommand.execute(new SetMessagePinnedInput(messageId, userId, true));
    }

    @DeleteMapping(ApiRoutes.MESSAGE_PIN)
    @Operation(summary = "Unpin a channel message")
    public MessageResponseDto unpin(@PathVariable UUID messageId,
        @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        return setMessagePinnedCommand.execute(new SetMessagePinnedInput(messageId, userId, false));
    }

    @GetMapping(ApiRoutes.CHANNEL_PINS)
    @Operation(summary = "List pinned messages and their total count in a channel")
    public PinnedMessagesResponseDto list(@PathVariable UUID channelId,
        @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return getPinnedMessagesCommand.execute(new GetPinnedMessagesInput(channelId, userId, pageable));
    }
}
