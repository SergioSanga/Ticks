package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.CreateNotificationInput;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class CreateNotificationCommand extends CommandExecutor<CreateNotificationInput, NotificationResponseDto> {

    private final NotificationService notificationService;

    public CreateNotificationCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected NotificationResponseDto onExecute(CreateNotificationInput input) {
        if (input.sourceEventId() != null && !input.sourceEventId().isBlank()) {
            return notificationService.createFromEvent(input.userId(), input.sourceEventId(), input.request());
        }
        return notificationService.create(input.userId(), input.request());
    }
}
