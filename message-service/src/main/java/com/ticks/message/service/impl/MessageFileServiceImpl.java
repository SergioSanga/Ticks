package com.ticks.message.service.impl;

import com.ticks.message.entity.MessageEntity;
import com.ticks.message.entity.MessageFileEntity;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.repository.MessageFileRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.MessageFileService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class MessageFileServiceImpl implements MessageFileService {

    private final MessageFileRepository messageFileRepository;
    private final MessageRepository messageRepository;
    private final MessageMapper messageMapper;
    private final WorkspaceServiceClient workspaceServiceClient;

    public MessageFileServiceImpl(MessageFileRepository messageFileRepository,
                                  MessageRepository messageRepository,
                                  MessageMapper messageMapper,
                                  WorkspaceServiceClient workspaceServiceClient) {
        this.messageFileRepository = messageFileRepository;
        this.messageRepository = messageRepository;
        this.messageMapper = messageMapper;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    @Transactional
    public void removeByFileItem(UUID fileItemId) {
        List<MessageFileEntity> attachments = messageFileRepository.findByFileItemIdAndDeletedFalse(fileItemId);
        if (attachments.isEmpty()) {
            return;
        }

        Map<UUID, MessageEntity> affectedMessages = new LinkedHashMap<>();
        for (MessageFileEntity attachment : attachments) {
            attachment.setDeleted(true);
            affectedMessages.putIfAbsent(attachment.getMessage().getId(), attachment.getMessage());
        }
        messageFileRepository.saveAll(attachments);

        log.debug("Detached file {} from {} message(s)", fileItemId, affectedMessages.size());

        affectedMessages.values().forEach(this::tombstoneIfEmpty);
    }

    private void tombstoneIfEmpty(MessageEntity message) {
        if (Boolean.TRUE.equals(message.getContentDeleted()) || hasVisibleContent(message)) {
            return;
        }

        messageMapper.applyTombstone(message);
        messageRepository.save(message);
        workspaceServiceClient.clearTasksByMessage(message.getId());

        log.debug("Message {} tombstoned after all its attachments were deleted", message.getId());
    }

    private boolean hasVisibleContent(MessageEntity message) {
        boolean hasText = message.getContent() != null && !message.getContent().isBlank();
        boolean hasAttachments = message.getFiles().stream().anyMatch(file -> !file.isDeleted());
        return hasText || hasAttachments;
    }
}
