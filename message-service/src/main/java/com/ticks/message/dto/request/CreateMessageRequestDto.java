package com.ticks.message.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ticks.message.constants.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateMessageRequestDto(
    @Schema(description = "Message content", example = "Hello everyone!")
    @Size(max = 4000, message = "{validation.message.content.size}")
    String content,

    @Schema(description = "Message type", example = "TEXT")
    MessageTypeEnum messageType,

    @Schema(description = "Parent message ID (for replies)")
    UUID parentId,

    @Schema(description = "IDs of files already uploaded to file-service to attach to this message")
    @Size(max = 10, message = "{validation.message.files.max}")
    List<UUID> fileItemIds
) {

    @JsonIgnore
    @AssertTrue(message = "{validation.message.content.required}")
    public boolean isContentOrAttachmentPresent() {
        return (content != null && !content.isBlank())
                || (fileItemIds != null && !fileItemIds.isEmpty());
    }
}
