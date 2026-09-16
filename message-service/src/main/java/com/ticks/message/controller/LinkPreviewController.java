package com.ticks.message.controller;

import com.ticks.message.command.input.GetMessageInput;
import com.ticks.message.command.message.GetMessageCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.LinkPreviewResponseDto;
import com.ticks.message.service.preview.LinkPreviewService;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.CONVERSATION_MESSAGES)
public class LinkPreviewController {
    private final GetMessageCommand getMessage;
    private final LinkPreviewService previews;

    public LinkPreviewController(GetMessageCommand getMessage, LinkPreviewService previews) {
        this.getMessage = getMessage;
        this.previews = previews;
    }

    @GetMapping("/{messageId}/link-previews")
    public CompletableFuture<ResponseEntity<List<LinkPreviewResponseDto>>> list(
            @PathVariable UUID conversationId, @PathVariable UUID messageId,
            @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId) {
        var message = getMessage.execute(new GetMessageInput(conversationId, messageId, userId));
        var result = Boolean.TRUE.equals(message.contentDeleted())
                ? CompletableFuture.completedFuture(List.<LinkPreviewResponseDto>of())
                : previews.previews(message.content());
        return result.thenApply(items -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(items));
    }
}
