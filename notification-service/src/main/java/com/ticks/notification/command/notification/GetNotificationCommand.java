package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.GetNotificationInput;
import com.ticks.notification.dto.response.NotificationResponseDto;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class GetNotificationCommand extends CommandExecutor<GetNotificationInput, NotificationResponseDto> {

    private final NotificationService notificationService;

    public GetNotificationCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected NotificationResponseDto onExecute(GetNotificationInput input) {
        return notificationService.findById(input.id(), input.userId());
    }
}
