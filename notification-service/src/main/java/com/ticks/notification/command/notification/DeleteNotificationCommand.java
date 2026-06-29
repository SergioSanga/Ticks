package com.ticks.notification.command.notification;

import com.ticks.notification.command.CommandExecutor;
import com.ticks.notification.command.input.DeleteNotificationInput;
import com.ticks.notification.service.NotificationService;
import org.springframework.stereotype.Service;

@Service
public class DeleteNotificationCommand extends CommandExecutor<DeleteNotificationInput, Void> {

    private final NotificationService notificationService;

    public DeleteNotificationCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    protected Void onExecute(DeleteNotificationInput input) {
        notificationService.delete(input.id(), input.userId());
        return null;
    }
}
