package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.MarkAsReadInput;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class MarkAsReadCommand extends CommandExecutor<MarkAsReadInput, NotificationResponseDto> {

    private final NotificationService notificationService;

    public MarkAsReadCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected NotificationResponseDto onExecute(MarkAsReadInput input) {
        return notificationService.markAsRead(input.id(), input.userId());
    }
}
